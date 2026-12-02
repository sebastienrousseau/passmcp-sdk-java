// SPDX-FileCopyrightText: 2026 Sebastien Rousseau <sebastian.rousseau@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package com.satellion.passmcp.sdk;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Package-private JSON-RPC 2.0 response envelope builders for {@link McpServer}.
 */
final class RpcEnvelope {
    private RpcEnvelope() {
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
