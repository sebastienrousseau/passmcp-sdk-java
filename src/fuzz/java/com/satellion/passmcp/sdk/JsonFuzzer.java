// SPDX-FileCopyrightText: 2026 Sebastien Rousseau <sebastienrousseau@users.noreply.github.com>
// SPDX-License-Identifier: Apache-2.0

package com.satellion.passmcp.sdk;

/**
 * Jazzer target for {@link Json}: any input either parses or is refused with
 * {@link IllegalArgumentException}, and whatever parses serialises and parses again.
 * Any other throwable (a stack overflow, a cast or null-pointer failure) is a finding.
 */
public final class JsonFuzzer {
    private JsonFuzzer() {
    }

    /** Entry point Jazzer and {@link FuzzReplay} call with one input. */
    public static void fuzzerTestOneInput(byte[] data) {
        String text = FuzzInput.utf8(data);
        Object parsed;
        try {
            parsed = Json.parse(text);
        } catch (IllegalArgumentException refused) {
            return;
        }
        String wire = Json.stringify(parsed);
        Json.parse(wire);
    }
}
