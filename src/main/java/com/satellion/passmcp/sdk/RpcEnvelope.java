// SPDX-FileCopyrightText: 2026 Sebastien Rousseau <sebastian.rousseau@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package com.satellion.passmcp.sdk;

import java.util.LinkedHashMap;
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
     * A request that names either key, any {@code server/discover}, and every request on a
     * stateless transport is; a bare request on a pipe is a handshake-revision request, and
     * {@code initialize} is the handshake itself.
     */
    static boolean requiresRequestMeta(String method, Map<String, Object> params, boolean statelessTransport) {
        Map<String, Object> meta = metaOf(params);
        if (meta.containsKey(PROTOCOL_VERSION_KEY) || meta.containsKey(CLIENT_CAPABILITIES_KEY)) {
            return true;
        }
        return !"initialize".equals(method) && (statelessTransport || "server/discover".equals(method));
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
}
