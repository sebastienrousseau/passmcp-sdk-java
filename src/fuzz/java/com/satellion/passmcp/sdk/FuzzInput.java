// SPDX-FileCopyrightText: 2026 Sebastien Rousseau <sebastienrousseau@users.noreply.github.com>
// SPDX-License-Identifier: Apache-2.0

package com.satellion.passmcp.sdk;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Decodes fuzz bytes; malformed UTF-8 becomes replacement characters, as a socket read would. */
final class FuzzInput {
    private FuzzInput() {
    }

    static String utf8(byte[] data) {
        return new String(data, StandardCharsets.UTF_8);
    }

    static String utf8(byte[] data, int from) {
        return utf8(Arrays.copyOfRange(data, from, data.length));
    }
}
