---
name: repository-rules
description: The rules specific to MCMembership — what this repository is, how it is built, and which local rule owns which surface.
---

# MCMembership Repository Rules

The hub for everything that is true of this repository and nowhere else. It links out
rather than restating: a rule with a subject of its own lives in its own file, and a
convention true for more than MCMembership belongs in the shared set, not here.

## Mode and shared set

* **Mode B — consumer.** This repository carries `AGENTS.md` and `.agents/` with local
  content only.
* The shared instruction set is served by the **`lxagents-agents-base`** MCP connector and
  is never vendored here. There is no `git/`, `planning/`, `prompts/`, or `creators/`
  folder in this repository, and there must never be one.
* Resolution, and what to do when the connector is unreachable, is
  `{shared}/rules/mcp-connector.md`. When it is unreachable, say so and work from this set
  alone — do not reconstruct shared rules from memory.
* This repository declares **no overrides**. See
  [`../index/root-index.md`](../index/root-index.md).

## What this project is

A Gradle multi-module Java 25 plugin for the Bukkit server family. Seven modules build one
distributed artifact: the universal `MCMembership` jar from `platforms/engine`, which
detects SpigotMC, PaperMC, or Folia at enable time and installs the matching scheduler.
Full orientation — layout, commands, entry points, gotchas — is
[`../wiki/context/repository-map.md`](../wiki/context/repository-map.md).

## The rules that own a surface

| Surface | Rule |
|---|---|
| Module layout, dependency direction, what may not gain a compile dependency | [`module-boundaries.md`](module-boundaries.md) |
| MCIdentity binding, platform detection, every reflective lookup | [`reflection-integration.md`](reflection-integration.md) |
| Building, testing, and verifying before a commit | [`build-and-test.md`](build-and-test.md) |
| Publishing libraries and what the distributed jar contains | [`publishing.md`](publishing.md) |

## Conventions the codebase already follows

* **Package root `io.github.mcnaberius`**, then the module name — `api`, `common`,
  `bukkit`, `engine`, `spigotmc`, `papermc`, `foliamc`. A new package carries a
  `package-info.java`, as every existing one does.
* **Java 25**, provisioned by the Gradle toolchain. Do not lower the toolchain to make a
  dependency resolve.
* **Gradle Groovy DSL**, with the configuration cache, parallel execution, and the build
  cache enabled in `gradle.properties`. A build change must stay configuration-cache safe:
  capture values at configuration time, never close over `project` in a task action —
  `platforms/engine/build.gradle` shows the pattern.
* **Version catalog** at `gradle/libs.versions.toml`. Module dependency versions are
  currently declared inline in each `build.gradle`; follow the file you are editing rather
  than converting one module in isolation.
* **Tests are JUnit 5** under `src/test/java`, mirroring the main package. Every platform
  module carries a structure test asserting its entry point wiring.

## What must not be introduced

* No `INDEX.md`, anywhere — see `{shared}/creators/index-creator.md`.
* No MCIdentity artifact, and no Paper or Spigot artifact on the engine's compile
  classpath — [`reflection-integration.md`](reflection-integration.md) and
  [`module-boundaries.md`](module-boundaries.md) say why.
* No credentials, tokens, or server paths committed. `ENGINE_PLUGIN_JAR_PATH`,
  `GITHUB_ACTOR`, and `GITHUB_TOKEN` are read from the environment and documented in
  [`../../wiki/environments/env.md`](../../wiki/environments/env.md).
* No version bump on your own initiative. `project-version` in `gradle.properties` is the
  only carrier — `{shared}/rules/versioning.md`.

## Generated paths — leave them alone

`build/`, `**/build/`, `.gradle/`, and the exported jar under the root `build/` directory
are build output and are git-ignored. Never commit a jar, and never edit a file under a
`build/` directory expecting it to survive.
