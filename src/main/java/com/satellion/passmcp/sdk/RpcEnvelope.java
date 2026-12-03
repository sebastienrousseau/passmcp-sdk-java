// SPDX-FileCopyrightText: 2026 Sebastien Rousseau <sebastienrousseau@users.noreply.github.com>
// SPDX-License-Identifier: Apache-2.0

package com.satellion.passmcp.sdk;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Package-private JSON-RPC 2.0 response envelope builders for {@link McpServer}.
 */
final class RpcEnvelope {
    static final String PROTOCOL_VERSION_KEY = "io.modelcontextprotocol/protocolVersion";
    static final String CLIENT_CAPABILITIES_KEY = "io.modelcontextprotocol/clientCapabilities";
    static final String MISSING_META_MESSAGE = "Invalid params: _meta must carry "
            + PROTOCOL_VERSION_KEY + " and " + CLIENT_CAPABILITIES_KEY;

    private RpcEnvelope() {
    }

    /**
     * Whether a request on a {@code 2026-07-28} server is held to the request {@code _meta} rule.
     * A request that names either key and any {@code server/discover} is; {@code initialize} is
     * the handshake itself and never is; any other request is when {@code bareIsModern}, which
     * the server sets unless the client has opened the handshake era with {@code initialize}.
     */
    static boolean requiresRequestMeta(String method, Map<String, Object> params, boolean bareIsModern) {
        Map<String, Object> meta = metaOf(params);
        if (meta.containsKey(PROTOCOL_VERSION_KEY) || meta.containsKey(CLIENT_CAPABILITIES_KEY)) {
            return true;
        }
        return !"initialize".equals(method) && (bareIsModern || "server/discover".equals(method));
    }

    /**
     * The {@code 2026-07-28} refusal for a request missing its {@code _meta} ({@code -32602}) or
     * naming a revision this SDK does not implement ({@code -32022}), or {@code null}.
     */
    static String statelessRefusal(Object id, String method, Map<String, Object> params, boolean bareIsModern) {
        if (requiresRequestMeta(method, params, bareIsModern) && !hasRequestMeta(params)) {
            return errorResponse(id, -32602, MISSING_META_MESSAGE, null);
        }
        String requested = metaProtocolVersion(params);
        if (requested != null && !McpServer.isSupportedRevision(requested)) {
            return unsupportedVersion(id, requested, McpServer.supportedRevisions());
        }
        return null;
    }

    /** The {@code _meta} protocol version string of {@code params}, or {@code null}. */
    static String metaProtocolVersion(Map<String, Object> params) {
        return metaOf(params).get(PROTOCOL_VERSION_KEY) instanceof String v ? v : null;
    }

    /** The {@code -32022} {@code UnsupportedProtocolVersionError} naming what is supported. */
    static String unsupportedVersion(Object id, String requested, List<String> supported) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("supported", supported);
        data.put("requested", requested);
        return errorResponse(id, -32022, "Unsupported protocol version", data);
    }

    /** Whether {@code params._meta} carries a protocol version string and a client capabilities object. */
    static boolean hasRequestMeta(Map<String, Object> params) {
        Map<String, Object> meta = metaOf(params);
        return meta.get(PROTOCOL_VERSION_KEY) instanceof String v && !v.isEmpty()
                && meta.get(CLIENT_CAPABILITIES_KEY) instanceof Map<?, ?>;
    }

    /** Whether {@code reply} is the {@code -32602} refusal of a request missing its {@code _meta}. */
    static boolean isMissingMetaReply(String reply) {
        if (!(Json.parseObject(reply).get("error") instanceof Map<?, ?> err)) {
            return false;
        }
        return err.get("code") instanceof Number code && code.intValue() == -32602
                && MISSING_META_MESSAGE.equals(err.get("message"));
    }

    /** Whether {@code reply} refuses the request's envelope, which HTTP answers with {@code 400}. */
    static boolean isRefusalReply(String reply) {
        if (isMissingMetaReply(reply)) {
            return true;
        }
        return Json.parseObject(reply).get("error") instanceof Map<?, ?> err
                && err.get("code") instanceof Number code && code.intValue() == -32022;
    }

    private static Map<String, Object> metaOf(Map<String, Object> params) {
        return params.get("_meta") instanceof Map<?, ?> meta ? Json.asObject(meta, "_meta") : Map.of();
    }

    static Object sanitizeId(Object rawId) {
        return (rawId instanceof String || rawId instanceof Number) ? rawId : null;
    }

    static String resultResponse(Object id, Object result) {
        Map<String, Object> env = new LinkedHashMap<>();
        env.put("jsonrpc", "2.0");
        env.put("id", id);
        env.put("result", result);
        return Json.stringify(env);
    }

    /**
     * Returns {@code result} led by the {@code 2026-07-28} {@code "resultType": "complete"} field,
     * with {@code serverInfo} merged into its {@code _meta}.
     */
    static Map<String, Object> completeResult(Map<String, Object> result, Map<String, Object> serverInfo) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("resultType", "complete");
        out.putAll(result);
        Map<String, Object> meta = new LinkedHashMap<>();
        if (result.get("_meta") instanceof Map<?, ?> existing) {
            meta.putAll(Json.asObject(existing, "_meta"));
        }
        meta.put("io.modelcontextprotocol/serverInfo", serverInfo);
        out.put("_meta", meta);
        return out;
    }

    static String errorResponse(Object id, int code, String message, Map<String, Object> data) {
        Map<String, Object> err = new LinkedHashMap<>();
        err.put("code", Integer.valueOf(code));
        err.put("message", message);
        if (data != null) err.put("data", data);
        Map<String, Object> env = new LinkedHashMap<>();
        env.put("jsonrpc", "2.0");
        env.put("id", id);
        env.put("error", err);
        return Json.stringify(env);
    }

    static Map<String, Object> extractParams(Object raw) {
        if (raw == null) return Map.of();
        return raw instanceof Map<?, ?> ? Json.asObject(raw, "params") : null;
    }

    static Map<String, Object> toolContentResult(
            String text, Map<String, Object> structured, boolean isError) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("content", List.of(Map.of("type", "text", "text", text)));
        if (structured != null) res.put("structuredContent", structured);
        res.put("isError", Boolean.valueOf(isError));
        return res;
    }

    static String validRpcMethod(Map<String, Object> req) {
        if (!"2.0".equals(req.get("jsonrpc"))) return null;
        return (req.get("method") instanceof String m && !m.isEmpty()) ? m : null;
    }
}
