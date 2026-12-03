#!/bin/bash -eu
# SPDX-FileCopyrightText: 2026 Sebastien Rousseau <sebastienrousseau@users.noreply.github.com>
# SPDX-License-Identifier: Apache-2.0
#
# Builds the Jazzer targets in src/fuzz/java into $OUT, one launcher script
# per target, with the committed seed corpus beside each. The builder's JDK
# is 17, so the sources compile with --release 17 here; the SDK itself
# targets 21 everywhere else.

classes=$WORK/classes
mkdir -p "$classes"
javac --release 17 -encoding UTF-8 -cp "$JAZZER_API_PATH" -d "$classes" \
  src/main/java/com/satellion/passmcp/sdk/*.java \
  src/fuzz/java/com/satellion/passmcp/sdk/*.java
jar cf "$OUT/passmcp-sdk-fuzz.jar" -C "$classes" .

for target in JsonFuzzer HttpProcessorFuzzer; do
  cat > "$OUT/$target" <<LAUNCHER
#!/bin/bash
# LLVMFuzzerTestOneInput marks this file as a fuzz target for the runner.
this_dir=\$(dirname "\$0")
if [[ "\$*" =~ (^| )-runs=[0-9]+(\$| ) ]]; then
  mem_settings='-Xmx1900m:-Xss900k'
else
  mem_settings='-Xmx2048m:-Xss1024k'
fi
LD_LIBRARY_PATH="$JVM_LD_LIBRARY_PATH":\$this_dir \\
\$this_dir/jazzer_driver --agent_path=\$this_dir/jazzer_agent_deploy.jar \\
  --cp=\$this_dir/passmcp-sdk-fuzz.jar \\
  --target_class=com.satellion.passmcp.sdk.$target \\
  --jvm_args="\$mem_settings" \\
  "\$@"
LAUNCHER
  chmod +x "$OUT/$target"
  (cd "fuzz/corpus/$target" && zip -q -r "$OUT/${target}_seed_corpus.zip" .)
done
