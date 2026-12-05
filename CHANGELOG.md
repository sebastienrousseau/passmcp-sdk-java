<!-- SPDX-FileCopyrightText: 2026 Sebastien Rousseau <sebastienrousseau@users.noreply.github.com> -->
<!-- SPDX-License-Identifier: Apache-2.0 -->

# Changelog

All notable changes to passmcp-sdk-java are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and versions are
[Semantic Versioning](https://semver.org/) shaped.

**This repository carries passmcp's version.** It is in lockstep with
[passmcp](https://github.com/sebastienrousseau/passmcp) ([ADR 0013](https://github.com/sebastienrousseau/passmcp/blob/main/docs/adr/0013-language-sdks-are-apache-satellites.md)):
it starts at `Status: Unreleased` on `feat/v0.0.10` and joins the family
release stream with its first signed tag.

## [Unreleased]

## [0.0.11] - 2026-12-03

### Added

- **`_meta["io.modelcontextprotocol/serverInfo"]` on every `2026-07-28`
  result**, merged with any existing `_meta` (list cache hints are kept).
- **Release source archive with SLSA build provenance**: each release attaches
  `passmcp-sdk-java-<version>.tar.gz` and its `.intoto.jsonl` bundle; verify
  with `gh attestation verify <archive> --owner sebastienrousseau`.
- **Fuzzing with ClusterFuzzLite and Jazzer**: `JsonFuzzer` and
  `HttpProcessorFuzzer` in `src/fuzz/java` run under ClusterFuzzLite on every
  pull request, and `make check` replays their seed corpus in `fuzz/corpus`.
  The dependencies and their approval are recorded in
  [ADR 0002](docs/adr/0002-fuzzing-and-release-provenance-dependencies.md).
- **Maven Central publication**: a pushed `v*` tag now also publishes
  `com.satellion:passmcp-sdk` (jar, sources and javadoc, each GPG-signed)
  through the Central Portal, from a `release` Maven profile that normal
  builds never activate. `scripts/verify-release-versions.sh` refuses a tag
  that differs from the `pom.xml` version. The plugins are recorded in
  ADR 0002.

### Fixed

- **Requests missing their `2026-07-28` `_meta` are refused**: a request whose
  `params._meta` lacks `io.modelcontextprotocol/protocolVersion` or
  `io.modelcontextprotocol/clientCapabilities` gets `-32602`, and HTTP `400`
  from `HttpProcessor` and `McpServer.handleHttp`. `initialize` and requests
  under an older `MCP-Protocol-Version` are still answered as
  handshake-revision traffic.
- **A bare stdio request is handshake-era only after `initialize`**: a dual-era
  server selects the older semantics from how the client opens, so a request
  without `_meta` from a client that never sent `initialize` now gets `-32602`
  instead of being served.
- **`MCP-Protocol-Version` is validated**: `HttpProcessor` answers an
  unsupported value with HTTP `400` and `UnsupportedProtocolVersionError`
  (`-32022`, `data.supported` and `data.requested`), and on `2026-07-28` a
  missing header (except on `initialize`) or one that disagrees with the
  body's `_meta` protocol version with `400` and `HeaderMismatch` (`-32020`).
  A `_meta` naming an unsupported revision gets `-32022` on every transport.
- **Handshake-era results carry no `2026-07-28` fields**: on a dual-era server,
  `initialize` and the bare requests after it no longer get `resultType`,
  `_meta` server info or SEP-2549 cache hints, a missing resource is `-32002`
  again, and `initialize` negotiates the client's requested handshake revision
  (or `2025-11-25`) instead of answering `2026-07-28`. `McpClient.discover()`
  sends the `2026-07-28` `_meta` even after a handshake.
- **`HttpTransport` sends the negotiated revision**: `initialize` goes without
  `MCP-Protocol-Version`, later requests carry the revision it negotiated (or
  the body's `_meta` version), and the `2026-07-28` mirrored headers are sent
  only on `2026-07-28` requests. `handshakeVersion()` reports the negotiated
  revision.
- **`McpClient` sends the required request `_meta`** on `2026-07-28`, so it is
  accepted by conforming servers, including this SDK's.
- **`resultType` is `"complete"` on every `2026-07-28` result**. `server/discover`
  answered `"discover"`, which no revision defines, and other results had none.
- **`resources/read` carries SEP-2549 `ttlMs` and `cacheScope`** on `2026-07-28`,
  as the list results already did.

## [0.0.10] - 2026-11-13

### Added

- **Initial Java MCP client and server core (`com.satellion:passmcp-sdk`)** covering MCP
  revisions `2025-06-18`, `2025-11-25`, and `2026-07-28`: capability-gated
  JSON-RPC 2.0 dispatch (`initialize`, `ping`, stateless `server/discover` with
  `_meta["io.modelcontextprotocol/serverInfo"]`, `tools/list`, `tools/call`,
  `resources/list`, `resources/templates/list`, `resources/read`, `prompts/list`,
  `prompts/get`), JSON Schema argument validation (`-32602`), `structuredContent`
  tool output, SEP-2164 unknown-resource errors (`-32602` with `error.data.uri` on
  `2026-07-28`), SEP-2549 list cache hints (`ttlMs` and `cacheScope`), strict HTTP
  `Origin` validation, and read-only-by-default client tool execution policy
  (`readOnlyHint: true`).
- **Stdio and Streamable HTTP transports** (`StdioServer`, `StdioTransport` over
  in-memory pipes and spawned child processes, `HttpProcessor` with JDK
  `HttpHandler` adapter, `2026-07-28` mirrored header `-32020` checks, `404`
  stateless unknown-method status, `Mcp-Session-Id` management, and `HttpTransport`
  with JDK `HttpClient` adapter) plus the runnable `StdioServerExample` reference
  server.
- **OAuth 2.1 + PKCE + metadata discovery (`OAuth`)** covering RFC 7636 `S256`
  PKCE verifier generation and verification, `WWW-Authenticate` Bearer challenge
  building/parsing, RFC 9728 Protected Resource Metadata URL derivation and strict
  `resource` binding validation, and RFC 8414 Authorization Server Metadata HTTPS
  + `S256` validation.
- **Offline `passmcp` attestation verifier** for `https://in-toto.io/Statement/v1`
  statements carrying `https://satellion.com/attestation/mcp-evaluation/v1`,
  recomputing SHA-256 and SHA-512 over the canonical target descriptor
  (`transport + "\n" + trim(endpoint)`) and verifying verdict counts, rubric
  presence, `covers(transport, endpoint)`, and `verdict_for(check_id)` against
  `passmcp-reporting`'s fixture.
