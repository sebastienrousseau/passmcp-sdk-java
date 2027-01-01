# SPDX-FileCopyrightText: 2026 Sebastien Rousseau <sebastienrousseau@users.noreply.github.com>
# SPDX-License-Identifier: Apache-2.0
#
# ClusterFuzzLite build image. The OSS-Fuzz JVM builder ships Jazzer (driver,
# agent and API) and a JDK, so the repository adds no fuzzing dependency of
# its own. Pinned by digest; Dependabot's docker ecosystem moves it.
FROM gcr.io/oss-fuzz-base/base-builder-jvm@sha256:de9a1788f953eef8ded20e249bcf379c59fcbbab1913d0f2a92ada29c1915c3e
COPY . $SRC/passmcp-sdk-java
WORKDIR $SRC/passmcp-sdk-java
COPY .clusterfuzzlite/build.sh $SRC/
