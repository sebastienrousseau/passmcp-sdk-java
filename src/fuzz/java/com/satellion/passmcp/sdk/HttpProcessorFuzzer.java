// SPDX-FileCopyrightText: 2026 Sebastien Rousseau <sebastienrousseau@users.noreply.github.com>
// SPDX-License-Identifier: Apache-2.0

package com.satellion.passmcp.sdk;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Jazzer target for {@link HttpProcessor} and {@link McpServer}: the first two bytes choose the
 * HTTP method and which headers are sent, the rest is the body. Every request must produce a
 * response; any throwable is a finding.
 */
public final class HttpProcessorFuzzer {
    private static final String[] METHODS = {"POST", "GET", "DELETE", "PUT"};
    private static final String[] VERSIONS = {"2026-07-28", "2025-11-25", "2025-06-18", "1999-01-01", ""};

    private HttpProcessorFuzzer() {
    }

    /** Entry point Jazzer and {@link FuzzReplay} call with one input. */
    public static void fuzzerTestOneInput(byte[] data) {
        int selector = data.length > 0 ? data[0] & 0xff : 0;
        int headerBits = data.length > 1 ? data[1] & 0xff : 0;
        String body = FuzzInput.utf8(data, Math.min(2, data.length));
        Map<String, String> headers = new LinkedHashMap<>();
        if ((headerBits & 1) != 0) headers.put("MCP-Protocol-Version", VERSIONS[(headerBits >> 4) % VERSIONS.length]);
        if ((headerBits & 2) != 0) headers.put("MCP-Method", "tools/call");
        if ((headerBits & 4) != 0) headers.put("MCP-Name", "status");
        if ((headerBits & 8) != 0) headers.put("Origin", "https://app.example.com");
        HttpProcessor proc = new HttpProcessor(server(selector)).enableSessions((selector & 4) != 0);
        HttpProcessor.HttpResponse resp = proc.handle(
                new HttpProcessor.HttpRequest(METHODS[selector % METHODS.length], "/mcp", headers, body));
        if (resp == null || resp.status() < 200 || resp.status() > 599) {
            throw new IllegalStateException("no valid HTTP status");
        }
        server(selector).handleJson(body);
    }

    private static McpServer server(int selector) {
        String revision = (selector & 8) != 0 ? McpServer.REVISION_2025_11_25 : McpServer.REVISION_2026_07_28;
        McpServer srv = new McpServer("fuzz", "0.0.11", revision)
                .setOriginGuard(new OriginGuard(List.of("https://app.example.com")));
        srv.registerTool(Tool.readOnly("status", "Read status"), args -> "green");
        srv.registerResource("mcp://r/1", "r1", "text/plain", uri -> "v");
        srv.registerPrompt("p", "prompt", args -> "hi");
        return srv;
    }
}
