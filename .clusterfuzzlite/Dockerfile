# SPDX-FileCopyrightText: 2026 Sebastien Rousseau <sebastienrousseau@users.noreply.github.com>
# SPDX-License-Identifier: Apache-2.0
#
# ClusterFuzzLite build image. The OSS-Fuzz JVM builder ships Jazzer (driver,
# agent and API) and a JDK, so the repository adds no fuzzing dependency of
# its own. Pinned by digest; Dependabot's docker ecosystem moves it.
FROM gcr.io/oss-fuzz-base/base-builder-jvm@sha256:c5c98b73a2aaf3273f19c88fefe1c6e41727efe06a87f14218088c2a032ef96b
COPY . $SRC/passmcp-sdk-java
WORKDIR $SRC/passmcp-sdk-java
COPY .clusterfuzzlite/build.sh $SRC/
