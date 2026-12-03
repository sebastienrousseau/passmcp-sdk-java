// SPDX-FileCopyrightText: 2026 Sebastien Rousseau <sebastienrousseau@users.noreply.github.com>
// SPDX-License-Identifier: Apache-2.0

package com.satellion.passmcp.sdk;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Replays the committed seed corpus through each fuzz target without Jazzer, so `make check`
 * catches a regression on a known input. Usage: {@code FuzzReplay <corpus-root>}.
 */
public final class FuzzReplay {
    private FuzzReplay() {
    }

    /** Runs every file under {@code <root>/<Target>/} through that target. */
    public static void main(String[] args) throws IOException {
        Path root = Path.of(args[0]);
        int total = replay(root.resolve("JsonFuzzer"), JsonFuzzer::fuzzerTestOneInput)
                + replay(root.resolve("HttpProcessorFuzzer"), HttpProcessorFuzzer::fuzzerTestOneInput);
        System.out.println("fuzz-replay: " + total + " seed inputs passed");
    }

    private static int replay(Path dir, Consumer<byte[]> target) throws IOException {
        List<Path> inputs;
        try (Stream<Path> files = Files.list(dir)) {
            inputs = files.filter(Files::isRegularFile).sorted().toList();
        }
        if (inputs.isEmpty()) {
            throw new IllegalStateException("no seed inputs in " + dir);
        }
        for (Path input : inputs) {
            target.accept(Files.readAllBytes(input));
        }
        return inputs.size();
    }
}
