// SPDX-FileCopyrightText: 2026 Sebastien Rousseau <sebastian.rousseau@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package com.satellion.passmcp.sdk;

import java.util.Map;

/**
 * Conformance suites for the {@code 2026-07-28} request and result envelope:
 * {@code resultType}, result {@code _meta}, and SEP-2549 hints on {@code resources/read}.
 */
public final class Revision2026TestSuite {
    private Revision2026TestSuite() {
    }

    /** Executes every suite and returns the number of suites completed. */
    public static int runAll() {
        testResultTypeOnEveryResult();
        testResourceReadCacheHints();
        testServerInfoOnEveryResultMeta();
        return 3;
    }

    private static void testResultTypeOnEveryResult() {
        McpClient client = McpClient.forServer(catalogServer());
        Map<String, Map<String, Object>> calls = Map.of(
                "server/discover", Map.of(),
                "tools/list", Map.of(),
                "tools/call", Map.of("name", "status"),
                "resources/read", Map.of("uri", "mcp://r/1"),
                "prompts/get", Map.of("name", "p"));
        for (Map.Entry<String, Map<String, Object>> call : calls.entrySet()) {
            Object type = client.rpc(call.getKey(), call.getValue()).get("resultType");
            check("complete".equals(type), call.getKey() + " resultType is \"complete\" (got " + type + ")");
        }
    }

    private static void testResourceReadCacheHints() {
        McpClient client = McpClient.forServer(catalogServer());
        Map<String, Object> res = client.rpc("resources/read", Map.of("uri", "mcp://r/1"));
        check(res.containsKey("ttlMs") && res.containsKey("cacheScope"), "resources/read carries ttlMs and cacheScope");
        CacheHints hints = CacheHints.fromResult(res);
        check(hints.ttlMs() == 15_000L && "public".equals(hints.cacheScope()), "resources/read SEP-2549 values");
    }

    private static void testServerInfoOnEveryResultMeta() {
        McpClient client = McpClient.forServer(catalogServer());
        Map<String, Map<String, Object>> calls = Map.of(
                "tools/list", Map.of(),
                "tools/call", Map.of("name", "status"),
                "resources/read", Map.of("uri", "mcp://r/1"),
                "prompts/get", Map.of("name", "p"));
        for (Map.Entry<String, Map<String, Object>> call : calls.entrySet()) {
            Map<String, Object> res = client.rpc(call.getKey(), call.getValue());
            check(res.get("_meta") instanceof Map<?, ?>, call.getKey() + " carries _meta");
            Map<String, Object> meta = Json.asObject(res.get("_meta"), "_meta");
            check(meta.get("io.modelcontextprotocol/serverInfo") instanceof Map<?, ?> info
                    && "rev2026".equals(info.get("name")), call.getKey() + " _meta carries serverInfo");
        }
        Map<String, Object> listed = client.rpc("tools/list", Map.of());
        check(CacheHints.fromMetaMap(Json.asObject(listed.get("_meta"), "_meta")).ttlMs() == 15_000L,
                "serverInfo merged into, not replacing, list _meta cache hints");
    }

    static McpServer catalogServer() {
        McpServer srv = new McpServer("rev2026", "0.0.11").setCacheHints(CacheHints.publicScope(15_000L));
        srv.registerTool(Tool.readOnly("status", "Read status"), args -> "green");
        srv.registerResource("mcp://r/1", "r1", "text/plain", uri -> "v");
        srv.registerPrompt("p", "prompt", args -> "hi");
        return srv;
    }

    static void check(boolean cond, String label) {
        if (!cond) {
            throw new AssertionError("Assertion failed: " + label);
        }
    }
}
