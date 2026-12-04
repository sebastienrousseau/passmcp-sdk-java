// SPDX-FileCopyrightText: 2026 Sebastien Rousseau <sebastienrousseau@users.noreply.github.com>
// SPDX-License-Identifier: Apache-2.0

package com.satellion.passmcp.sdk;

import java.util.ArrayList;
import java.util.List;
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
        testClientSendsRequestMeta();
        testMissingRequestMetaRejected();
        testMissingRequestMetaOverHttp();
        testBareRequestNeedsInitializeOnPipe();
        testUnsupportedMetaVersionRejected();
        testProtocolVersionHeaderValidated();
        testHandshakeResultsCarryNoModernFields();
        testHttpTransportSendsNegotiatedVersion();
        return 11;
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

    private static void testClientSendsRequestMeta() {
        McpServer srv = catalogServer();
        List<String> sent = new ArrayList<>();
        McpClient client = new McpClient(raw -> {
            sent.add(raw);
            return srv.handleJson(raw);
        });
        client.discover();
        client.callTool("status", Map.of());
        client.readResource("mcp://r/1");
        check(sent.size() == 3, "discover, tools/call, resources/read sent");
        for (String raw : sent) {
            Map<String, Object> params = Json.asObject(Json.parseObject(raw).get("params"), "params");
            check(params.get("_meta") instanceof Map<?, ?>, "request carries params._meta: " + raw);
            Map<String, Object> meta = Json.asObject(params.get("_meta"), "_meta");
            check("2026-07-28".equals(meta.get("io.modelcontextprotocol/protocolVersion")),
                    "request _meta carries protocolVersion: " + raw);
            check(meta.get("io.modelcontextprotocol/clientCapabilities") instanceof Map<?, ?>,
                    "request _meta carries clientCapabilities: " + raw);
        }
    }

    private static final String PV = "\"io.modelcontextprotocol/protocolVersion\":\"2026-07-28\"";
    private static final String CC = "\"io.modelcontextprotocol/clientCapabilities\":{}";

    private static void testMissingRequestMetaRejected() {
        McpServer srv = catalogServer();
        expectCode(srv.handleJson(request("tools/list", "{\"_meta\":{" + PV + "}}")), -32602,
                "_meta without clientCapabilities");
        expectCode(srv.handleJson(request("tools/list", "{\"_meta\":{" + CC + "}}")), -32602,
                "_meta without protocolVersion");
        expectCode(srv.handleJson(request("server/discover", "{}")), -32602, "server/discover without _meta");
        expectCode(srv.handleJson(request("tools/list", "{\"_meta\":{" + PV + ",\"io.modelcontextprotocol/"
                + "clientCapabilities\":true}}")), -32602, "clientCapabilities that is not an object");
        check(isResult(srv.handleJson(request("tools/list", "{\"_meta\":{" + PV + "," + CC + "}}"))),
                "complete _meta answered");
        check(isResult(srv.handleJson(request("initialize", "{\"protocolVersion\":\"2025-11-25\"}"))),
                "handshake-era initialize still answered");
        check(isResult(srv.handleJson(request("tools/list", "{}"))), "handshake-era request without _meta answered");
        McpServer legacy = new McpServer("legacy", "0.0.11", McpServer.REVISION_2025_11_25);
        legacy.registerTool(Tool.readOnly("t", "tool"), args -> "ok");
        check(isResult(legacy.handleJson(request("tools/list", "{\"_meta\":{" + PV + "}}"))),
                "older-revision server does not apply the 2026-07-28 rule");
    }

    private static void testMissingRequestMetaOverHttp() {
        McpServer srv = catalogServer();
        HttpProcessor proc = new HttpProcessor(srv);
        Map<String, String> modern = Map.of("MCP-Protocol-Version", "2026-07-28", "MCP-Method", "tools/list");
        HttpProcessor.HttpResponse partial = proc.handle(new HttpProcessor.HttpRequest(
                "POST", "/mcp", modern, request("tools/list", "{\"_meta\":{" + PV + "}}")));
        check(partial.status() == 400, "HTTP 400 for missing clientCapabilities (got " + partial.status() + ")");
        expectCode(partial.body(), -32602, "HTTP body -32602 for missing clientCapabilities");
        HttpProcessor.HttpResponse bare = proc.handle(new HttpProcessor.HttpRequest(
                "POST", "/mcp", modern, request("tools/list", "{}")));
        check(bare.status() == 400, "HTTP 400 for a 2026-07-28 request with no _meta (got " + bare.status() + ")");
        HttpProcessor.HttpResponse older = proc.handle(new HttpProcessor.HttpRequest(
                "POST", "/mcp", Map.of("MCP-Protocol-Version", "2025-11-25"), request("tools/list", "{}")));
        check(older.status() == 200 && isResult(older.body()), "2025-11-25 request without _meta answered");
        McpServer.HttpReply simple = srv.handleHttp(null, request("server/discover", "{}"));
        check(simple.status() == 400, "handleHttp 400 for server/discover with no _meta (got " + simple.status() + ")");
    }

    private static void testBareRequestNeedsInitializeOnPipe() {
        McpServer srv = catalogServer();
        expectCode(srv.handleJson(request("tools/list", "{}")), -32602,
                "bare request before any initialize");
        check(isResult(srv.handleJson(request("initialize", "{\"protocolVersion\":\"2025-11-25\"}"))),
                "initialize opens the handshake era");
        check(isResult(srv.handleJson(request("tools/list", "{}"))), "bare request after initialize answered");
    }

    private static void testUnsupportedMetaVersionRejected() {
        McpServer srv = catalogServer();
        String reply = srv.handleJson(request("tools/list",
                "{\"_meta\":{\"io.modelcontextprotocol/protocolVersion\":\"1999-01-01\"," + CC + "}}"));
        expectUnsupported(reply, "1999-01-01", "_meta naming an unknown revision");
    }

    private static void testProtocolVersionHeaderValidated() {
        HttpProcessor proc = new HttpProcessor(catalogServer());
        String full = "{\"_meta\":{" + PV + "," + CC + "}}";
        HttpProcessor.HttpResponse missing = post(proc, Map.of(), request("tools/list", full));
        check(missing.status() == 400, "HTTP 400 for a missing MCP-Protocol-Version (got " + missing.status() + ")");
        expectCode(missing.body(), -32020, "missing MCP-Protocol-Version");
        HttpProcessor.HttpResponse init = post(proc, Map.of(),
                request("initialize", "{\"protocolVersion\":\"2025-11-25\"}"));
        check(init.status() == 200 && isResult(init.body()), "initialize opens without the header");
        HttpProcessor.HttpResponse bogus = post(proc, Map.of("MCP-Protocol-Version", "1999-01-01"),
                request("tools/list", full));
        check(bogus.status() == 400, "HTTP 400 for an unsupported MCP-Protocol-Version (got " + bogus.status() + ")");
        expectUnsupported(bogus.body(), "1999-01-01", "unsupported MCP-Protocol-Version");
        HttpProcessor.HttpResponse differs = post(proc, Map.of("MCP-Protocol-Version", "2025-11-25"),
                request("tools/list", full));
        check(differs.status() == 400, "HTTP 400 when the header and _meta disagree (got " + differs.status() + ")");
        expectCode(differs.body(), -32020, "header and _meta disagree");
        McpServer legacy = new McpServer("legacy", "0.0.11", McpServer.REVISION_2025_11_25);
        HttpProcessor.HttpResponse oldBogus = post(new HttpProcessor(legacy),
                Map.of("MCP-Protocol-Version", "1999-01-01"), request("ping", "{}"));
        check(oldBogus.status() == 400, "handshake server rejects an unsupported header (got " + oldBogus.status() + ")");
    }

    private static void testHandshakeResultsCarryNoModernFields() {
        McpServer srv = catalogServer();
        Map<String, Object> init = result(srv.handleJson(request("initialize", "{\"protocolVersion\":\"2025-06-18\"}")));
        check("2025-06-18".equals(init.get("protocolVersion")), "initialize negotiates the requested older revision");
        assertHandshakeShape(init, "initialize");
        Map<String, Object> asked2026 = result(catalogServer().handleJson(
                request("initialize", "{\"protocolVersion\":\"2026-07-28\"}")));
        check("2025-11-25".equals(asked2026.get("protocolVersion")),
                "initialize asking for 2026-07-28 negotiates the newest handshake revision, got " + asked2026);
        for (String method : List.of("tools/list", "resources/list", "prompts/list")) {
            assertHandshakeShape(result(srv.handleJson(request(method, "{}"))), method);
        }
        assertHandshakeShape(result(srv.handleJson(request("resources/read", "{\"uri\":\"mcp://r/1\"}"))), "resources/read");
        expectCode(srv.handleJson(request("resources/read", "{\"uri\":\"mcp://missing\"}")), -32002,
                "handshake-era missing resource");
        Map<String, Object> modern = result(srv.handleJson(request("tools/list", "{\"_meta\":{" + PV + "," + CC + "}}")));
        check("complete".equals(modern.get("resultType")), "a 2026-07-28 request after initialize is still stateless");
    }

    private static void testHttpTransportSendsNegotiatedVersion() {
        HttpProcessor proc = new HttpProcessor(catalogServer());
        List<HttpProcessor.HttpRequest> seen = new ArrayList<>();
        HttpTransport transport = new HttpTransport("/mcp", req -> {
            seen.add(req);
            return proc.handle(req);
        });
        McpClient client = new McpClient(transport);
        client.initialize();
        check(client.listTools().size() == 1, "tools/list over a handshake session");
        check(seen.size() == 3, "initialize, notifications/initialized, tools/list sent (got " + seen.size() + ")");
        check(seen.get(0).header("MCP-Protocol-Version") == null, "initialize carries no MCP-Protocol-Version");
        for (HttpProcessor.HttpRequest later : seen.subList(1, 3)) {
            check("2025-11-25".equals(later.header("MCP-Protocol-Version")),
                    "after initialize the negotiated revision is sent, got " + later.header("MCP-Protocol-Version"));
            check(later.header("MCP-Method") == null, "no 2026-07-28 mirrored headers on a handshake session");
        }
        seen.clear();
        new McpClient(new HttpTransport("/mcp", req -> {
            seen.add(req);
            return proc.handle(req);
        })).discover();
        check("2026-07-28".equals(seen.get(0).header("MCP-Protocol-Version"))
                && "server/discover".equals(seen.get(0).header("MCP-Method")), "a fresh client speaks 2026-07-28");
    }

    private static Map<String, Object> result(String reply) {
        Object res = Json.parseObject(reply).get("result");
        check(res instanceof Map<?, ?>, "want a result, got " + reply);
        return Json.asObject(res, "result");
    }

    private static void assertHandshakeShape(Map<String, Object> res, String label) {
        check(!res.containsKey("resultType") && !res.containsKey("_meta") && !res.containsKey("ttlMs")
                && !res.containsKey("cacheScope"), label + ": handshake-era result has no 2026-07-28 fields, got " + res);
    }

    private static HttpProcessor.HttpResponse post(HttpProcessor proc, Map<String, String> headers, String body) {
        return proc.handle(new HttpProcessor.HttpRequest("POST", "/mcp", headers, body));
    }

    private static void expectUnsupported(String reply, String requested, String label) {
        expectCode(reply, -32022, label);
        Map<String, Object> err = Json.asObject(Json.parseObject(reply).get("error"), "error");
        check(err.get("data") instanceof Map<?, ?> d && requested.equals(d.get("requested"))
                && d.get("supported") instanceof List<?> l && l.contains("2026-07-28"),
                label + ": data names supported and requested, got " + reply);
    }

    private static String request(String method, String paramsJson) {
        return "{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"" + method + "\",\"params\":" + paramsJson + "}";
    }

    private static boolean isResult(String reply) {
        return Json.parseObject(reply).get("result") instanceof Map<?, ?>;
    }

    private static void expectCode(String reply, int code, String label) {
        Object err = Json.parseObject(reply).get("error");
        check(err instanceof Map<?, ?> e && e.get("code") instanceof Number n && n.intValue() == code,
                label + ": want error " + code + ", got " + reply);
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
