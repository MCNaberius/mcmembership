---
name: Repository Conventions
description: The code conventions mcmembership follows and the things that must never be introduced into it.
tags:
  - agents/domain
  - area/conventions
related:
  - "[[module-boundaries]]"
  - "[[reflection-integration]]"
  - "[[membership-model]]"
source-paths:
  - build.gradle
  - gradle.properties
  - gradle/libs.versions.toml
updated: 2026-12-05
---

# Repository Conventions

These rules hold for every change in this repository.

These rules hold for every change in this repository. Orientation (layout, entry points)
is in [[repository-map|Repository Map]].

## Conventions the codebase follows

* **Package root `io.github.mcnaberius`**, then the module name: `api`, `common`, `tools`,
  `bukkit`, `engine`, `spigotmc`, `papermc`, `foliamc`. The central backend is the one
  exception and lives under `io.github.mcnaberius.mcmembership.common.central`. A new
  package carries a `package-info.java`, as every existing one does.
* **Java 25**, provisioned by the Gradle toolchain. Do not lower the toolchain to make a
  dependency resolve.
* **Gradle Groovy DSL.** The root `build.gradle` applies the shared
  `io.github.mcengine.build-logic` convention plugin and sets only what differs from its
  defaults.
* **Configuration cache, parallel execution and build cache** are on in
  `gradle.properties`. A build change must stay configuration-cache safe: capture values at
  configuration time and never close over `project` in a task action.
  `platforms/engine/build.gradle` shows the pattern.
* **Version catalog** at `gradle/libs.versions.toml`. Module dependency versions are
  currently declared inline in each `build.gradle`; follow the file you are editing rather
  than converting one module in isolation.
* **Tests are JUnit Jupiter (`6.1.0` in `api/build.gradle`)** under `src/test/java`, mirroring the main package. Every platform
  module and the engine carry a structure test asserting the entry point wiring.

## What must not be introduced

* No compile dependency on MCIdentity or MCAgents, and no second server API in a module.
  See [[reflection-integration|Reflection Integration]] and
  [[module-boundaries|Module Boundaries]].
* No switch over account types and no key by account UUID alone. See
  [[membership-model|The Membership Model]].
* No credentials, tokens or server paths committed. `ENGINE_PLUGIN_JAR_PATH`,
  `GITHUB_ACTOR` and `GITHUB_TOKEN` are read from the environment and documented in
  `wiki/environments/env.md`.
* No version change without the owner's approval. `project-version` in
  `gradle.properties` is the only version carrier; it feeds the published libraries, the
  jar and the expanded `plugin.yml`.
* No committed build output. `build/`, `**/build/`, `.gradle/` and the exported jar are
  git-ignored; never edit a file under a `build/` directory expecting it to survive.
