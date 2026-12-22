# SPDX-FileCopyrightText: 2026 Sebastien Rousseau <sebastienrousseau@users.noreply.github.com>
# SPDX-License-Identifier: Apache-2.0
#
# ClusterFuzzLite build image. The OSS-Fuzz JVM builder ships Jazzer (driver,
# agent and API) and a JDK, so the repository adds no fuzzing dependency of
# its own. Pinned by digest; Dependabot's docker ecosystem moves it.
FROM gcr.io/oss-fuzz-base/base-builder-jvm@sha256:1ef9292bf219468e44da4cff81642a9dc91674d52ed9ff4401132ac1e577784d
COPY . $SRC/passmcp-sdk-java
WORKDIR $SRC/passmcp-sdk-java
COPY .clusterfuzzlite/build.sh $SRC/
