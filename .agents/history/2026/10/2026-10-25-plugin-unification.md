---
name: 2026-10-25 Plugin Unification
description: Record of the cross-plugin unification, shared Publish/Release workflows from MCEngine/actions, Minecraft 26.3 support, and a tools/ sub-project for MCAgents.
tags:
  - agents/history
  - area/ci
date: 2026-10-25
---

# 2026-10-25 Plugin Unification

*Opened on project version 1.1.0. The version is unchanged by this work.*

## Goal

Every MCEngine-family plugin releases the same way, builds against the latest Minecraft
release, and exposes its features to MCAgents as AI tools — without each repository
carrying its own copy of the logic.

## Objective

* `.github/workflows/publish.yml` and `release.yml` exist here and only call the shared
  workflows in `MCEngine/actions`.
* The platform modules compile against the Minecraft 26.3 server APIs, and
  `./gradlew build` passes.
* A `tools/` sub-project at the repository root provides MCAgents `AITool`s, following
  `MCPaimon/mcagents/TOOL_CREATOR.md`.

## Detail and constraints

* The `platforms/engine` universal-jar architecture from MCIdentity is already in place
  here (engine bundles spigotmc, papermc and foliamc and picks the scheduler at runtime),
  so no structural change is made to it.
* `project-version` is not bumped and no `wiki/logs/` directory is created, so there is
  no release task in this chain.
* *Later:* the owner approved a release, so tasks 5 and 6 were added and the chain closes on
  version 1.2.0 — the line above is kept as it was written.
* The same branch names are used in every plugin repository; `MCEngine/actions` merges
  first, and the tools task waits for `MCPaimon/mcagents`.

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Task record | `chore/plugin-unification-plan` | #25 |
| 2 | Shared Publish and Release callers | `ci/release-workflows` | #26 |
| 3 | Minecraft 26.3 support | `build/minecraft-26-3` | #28 |
| 4 | MCAgents tools sub-project | `feat/agent-tools` | #29 |
| 5 | Publish only after a release branch merges | `ci/release-branch-gate` | #30 |
| 6 | Release 1.2.0 | `release/1.2.0` | #31 |

## Entries

### Task 1 — chore/plugin-unification-plan

Record created before any of the work, with the task list above. Nothing else changed.

### Task 2 — ci/release-workflows

Added `.github/workflows/publish.yml` and `release.yml` as thin callers of
`MCEngine/actions` (merged there first). Release attaches `MCMembership-{version}.jar` from
`platforms/engine`.
The next task depends on nothing from this one.

### Task 2 follow-up — fix/release-package-access

The shared workflows now pass the package token to every Gradle step
(MCEngine/actions#2), and their Release build asks for `packages: read`, so the
Release caller grants it. Without it the run failed to start.

### Task 3 — build/minecraft-26-3

The spigot, paper and folia APIs moved to the 26.3 line (spigot `26.3-R0.1-SNAPSHOT`,
paper `26.3.build`, folia `26.3.build.5-alpha`, because Folia has no stable 26.3 build
yet). The engine layout already matched MCIdentity, so nothing structural changed.
`./gradlew build` passes locally.

### Task 4 — feat/agent-tools

Added the pure-Java `tools` module (`include 'tools'`, depends on `api` only, shaded by the
engine, not published) with two read-only tools for normal players:

* `get_my_memberships` — the caller's own active memberships, each with its expiry and time left.
* `check_my_membership` — whether the caller's own account holds one `type`, and when it expires.

Both fail closed for anything but an online `player` caller and never take a player or account
argument. They implement a local `PluginTool` mirror of MCAgents' `AITool`; MCAgents is bound by
reflection, not by `io.github.mcpaimon:mcagents-tools`, because that registry belongs to another
organisation. `MCAgentsToolAdapter` builds the `AITool` proxy from MCAgents' classloader;
`bukkit/agents/MCAgentsToolRegistrar` registers it on enable (one info line when MCAgents is
absent, one warning when it cannot be bound), and `BukkitMembershipToolPort` reads through the
same account source and provider as `/membership`. Every `plugin.yml` is now
`softdepend: [MCIdentity, MCAgents]`, and the four structure tests assert that line. Tests:
`MembershipToolsTest` (tools) and `MCAgentsToolRegistrarTest` (bukkit), against fixtures at
MCAgents' real class names. Human page: `wiki/information/ai-tools.md`.

Left: not exercised on a live server with MCAgents installed; MCAgents has no
`unregisterTool`, so a tool registered before a reload answers "not ready" until restart.
`.agents/rules/module-boundaries.md` ("seven modules") and `reflection-integration.md` (MCIdentity
and the server flavour only) are stale and were reported as discovery findings.

### Task 5 — ci/release-branch-gate

`.github/workflows/publish.yml` now triggers on a merged pull request from a
`release/{version}` branch into `master` instead of on every push to `master`;
`workflow_dispatch` stays as the retry. `release.yml` follows Publish runs on `release/**`
and `master`. The logic — including the check that `{version}` is the merged
`project-version` — lives in `MCEngine/actions` (MCEngine/actions#3); the callers here only
gate on the event.

### Task 6 — release/1.2.0

Owner-approved minor bump: `project-version` 1.1.0 → 1.2.0 in `gradle.properties`.
`wiki/logs/1/2/0/CHANGELOG.md` records #27 (the task 2 follow-up), #28, #29 and #30 against
1.2.0, with its row at the top of `.agents/index/logs-index.md`. The version stated in
`wiki/information/api.md` and `.agents/wiki/context/repository-map.md` moved with it.
`./gradlew build` passes.

## State

**Done.** Closed on version 1.2.0. Merging `release/1.2.0` is what publishes it and tags
`v1.2.0`.
