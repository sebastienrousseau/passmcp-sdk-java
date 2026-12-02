<!-- SPDX-FileCopyrightText: 2026 Sebastien Rousseau <sebastian.rousseau@gmail.com> -->
<!-- SPDX-License-Identifier: Apache-2.0 -->

# 0002 - Fuzzing and release provenance dependencies

**Status:** Accepted · **Date:** 2026-12-02

## Context

The SDK has no runtime dependencies, and every new third-party dependency of
any kind needs the maintainer's approval by name (`~/Code/AGENTS.md` §11).
OpenSSF Scorecard's Fuzzing and Signed-Releases checks, and the L3 supply
chain tier, ask for fuzzing and for attested release artifacts, which this
repository cannot build in-house at a reasonable cost: a coverage-guided JVM
fuzzer and a Sigstore signing client are each large, security-sensitive
projects.

## Decision

The maintainer approved these on 2026-12-02. Each is pinned, used only in CI,
and none reaches the published library.

| Dependency | Used for | Pinned as |
|---|---|---|
| ClusterFuzzLite (`google/clusterfuzzlite` build and run actions) | Fuzzing pull requests in CI | Full commit SHA of `v1` in `.github/workflows/cflite_pr.yml` |
| OSS-Fuzz JVM builder image (`gcr.io/oss-fuzz-base/base-builder-jvm`) | The build image ClusterFuzzLite runs; it ships Jazzer and a JDK | Image digest in `.clusterfuzzlite/Dockerfile` |
| Jazzer (driver, agent and API, from the builder image) | Coverage-guided fuzzing of `src/fuzz/java` | Comes with the pinned image; the targets use only the `fuzzerTestOneInput(byte[])` entry point, so nothing is added to `pom.xml` |
| `actions/attest-build-provenance` | SLSA build provenance for the release archive | Full commit SHA in `.github/workflows/release.yml` |

ClusterFuzzLite is preferred over other fuzzing setups wherever a language
supports it; that is the maintainer's standing rule across repositories.

## Consequences

- `make check` replays the committed seed corpus (`fuzz/corpus/`) through the
  same targets without Jazzer, so a regression on a known input fails locally.
- The builder image's JDK is 17, so `.clusterfuzzlite/build.sh` compiles with
  `--release 17`. A Java 21 language feature in `src/main` would break the
  fuzz build first; it then needs a JDK 21 in the image.
- Dependabot moves the image digest (docker ecosystem) and the action SHAs.
