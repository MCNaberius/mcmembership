---
name: 2026-09-01 Repository State
description: MCMembership's known state after the agent instruction system was set up, what exists, what does not, and the next obvious step.
tags:
  - agents/history
  - area/repository
date: 2026-09-01
---

# 2026-09-01 Repository State

*Last updated: the 1.6.0 release, on project version 1.6.0.*

## What this repository is

MCMembership — a Gradle multi-module Java 25 plugin for SpigotMC, PaperMC, and Folia, group
`io.github.mcnaberius`, remote `MCNaberius/mcmembership`, default branch `master`, MIT
licensed to MCNaberius (2026). Version `1.6.0`.

## The stack, as verified

* Seven modules: `api`, `common`, `bukkit`, `platforms/{spigotmc,papermc,foliamc,engine}`.
* `./gradlew build` passes end to end: 9 test classes and 32 tests across `api`, `common`,
  `bukkit`, the three platform modules and the engine, then the shaded
  `MCMembership-1.1.0.jar` exported to the root `build/` directory. No credentials were
  needed. `api` has had a test source set since the account contract landed.
* Java 25 toolchain provisioned by the build; configuration cache, parallel execution and
  the build cache all on.
* Server APIs are on the **26.2** line: `spigot-api 26.2-R0.1-SNAPSHOT`,
  `paper-api 26.2.build.+`, `folia-api 26.2.build.7-beta` — Folia publishes no 26.2 stable,
  so its newest is a beta.
* The server flavour is bound by runtime reflection, never compiled against. MCIdentity is
  not read at all since 2.0.0.
* **Memberships belong to the player.** `AbstractMCMembershipPlugin.bindAccountSource()`
  binds account type `player` keyed by the player UUID once at enable time, with the join
  and quit cache listener. `MembershipAccountSource` in `api` carries the pair, and
  `getAccountSource()` exposes it to consumers.

* **Released 1.2.0** (`release/1.2.0`): the MCAgents `tools` module, the Minecraft 26.3
  server APIs (superseding the 26.2 line above), and Publish gated on a merged
  `release/{version}` pull request — `wiki/logs/1/2/0/CHANGELOG.md`.
* **Released 1.3.0** (`release/1.3.0`): the `agents` block — `agents.model` /
  `agents.token`, `global` by default, resolved from MCAgents 6.2.0's getters —
  `wiki/logs/1/3/0/CHANGELOG.md`.
* **Released 1.4.0** (`release/1.4.0`): the nine `agents` modalities read one by one —
  `wiki/logs/1/4/0/CHANGELOG.md`.
* **Released 1.5.0** (`release/1.5.0`): `database.type: central`, memberships on the central
  server (MCEngine/server-expressjs) through the shared `central_server` block, in
  `io.github.mcnaberius.mcmembership.common.central` — `wiki/logs/1/5/0/CHANGELOG.md` and
  `../tasks/central-backend.md`.
* **Released 1.6.0** (`release/1.6.0`): `/membership` guarded by
  `mcnaberius.mcmembership.command.use` (default `true`), and the bootstrap, MCIdentity bridge,
  central backend and SQL backends split by responsibility — `wiki/logs/1/6/0/CHANGELOG.md`
  and `../tasks/plugin-refactor.md`.

## What the instruction system now contains

* **Mode B — consumer.** `AGENTS.md` carries the `lxagents-agents-base` bootstrap; the
  shared set is resolved over the connector and nothing shared is vendored here.
* `.agents/rules/` — `repository`, `module-boundaries`, `reflection-integration`,
  `build-and-test`, `publishing`.
* `.agents/wiki/` — `context/repository-map`, `domain/membership-model`.
* `.agents/skills/` — `platforms/add-platform`, `storage/add-database-backend` (moved from
  the former `wiki/sop/`), `tools/add-ai-tool`, `integrations/bind-reflective-type`.
* `.agents/index/` — seven indexes, root router with an **empty override table**.
* `wiki/` — restructured into `information/` and `environments/`; `wiki/logs/1/1/0/`
  carries the first changelog.
* No overrides are declared, and no local file's `name` collides with a shared one.

## What is not built

* No CI: there is no `.github/` directory, so nothing runs tests on push. The pre-commit
  checks in `.agents/rules/build-and-test.md` are manual.
* No live-server verification of the player binding. The tests cover the contracts, the
  descriptors and the wiring; join and quit have not been exercised on a running server.
* No `wiki/logs/` history before `1.1.0` — the tree starts at the current version.
* The version catalog at `gradle/libs.versions.toml` is barely used; module dependencies
  are declared inline in each `build.gradle`.

## Next obvious step

Run the player binding on a test server, the one part no test can cover.
`.agents/rules/reflection-integration.md` still describes the removed MCIdentity bridge; it is
reported as a discovery finding and awaits selection, since instruction files are gated.

## 2026-11-14

Profession wearing (`../tasks/profession-wearing.md`): MCIdentity 5.0.0 keeps one character
per player UUID, so every membership is keyed to `player` and the identity binding,
`api.identity`, `bukkit.identity`, `MCMembershipIdentityListener` and `AccountTypes.IDENTITY`
are gone. Released as 2.0.0.
