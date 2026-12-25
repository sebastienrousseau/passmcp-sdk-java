# SPDX-FileCopyrightText: 2026 Sebastien Rousseau <sebastienrousseau@users.noreply.github.com>
# SPDX-License-Identifier: Apache-2.0
#
# ClusterFuzzLite build image. The OSS-Fuzz JVM builder ships Jazzer (driver,
# agent and API) and a JDK, so the repository adds no fuzzing dependency of
# its own. Pinned by digest; Dependabot's docker ecosystem moves it.
FROM gcr.io/oss-fuzz-base/base-builder-jvm@sha256:8fb0c1b36d82a30c3449ad0cb5852dfa25b2953b1d74b73bc4956e5879ef727a
COPY . $SRC/passmcp-sdk-java
WORKDIR $SRC/passmcp-sdk-java
COPY .clusterfuzzlite/build.sh $SRC/
