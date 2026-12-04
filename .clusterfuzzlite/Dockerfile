# SPDX-FileCopyrightText: 2026 Sebastien Rousseau <sebastienrousseau@users.noreply.github.com>
# SPDX-License-Identifier: Apache-2.0
#
# ClusterFuzzLite build image. The OSS-Fuzz JVM builder ships Jazzer (driver,
# agent and API) and a JDK, so the repository adds no fuzzing dependency of
# its own. Pinned by digest; Dependabot's docker ecosystem moves it.
FROM gcr.io/oss-fuzz-base/base-builder-jvm@sha256:bfd2f9a8cacf6a4d887ddc0ee5c72f8221f0a35fa71863399686d19b47209d20
COPY . $SRC/passmcp-sdk-java
WORKDIR $SRC/passmcp-sdk-java
COPY .clusterfuzzlite/build.sh $SRC/
