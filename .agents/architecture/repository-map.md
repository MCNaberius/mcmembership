---
name: Repository Map
description: Layout, entry points, config blocks and descriptor of the mcmembership repository.
tags:
  - agents/domain
  - area/architecture
related:
  - "[[module-boundaries]]"
  - "[[membership-model]]"
  - "[[gradle-build]]"
source-paths:
  - settings.gradle
  - gradle.properties
  - api/
  - common/
  - tools/
  - bukkit/
  - platforms/
updated: 2026-12-22
---

# Repository Map

Orientation for `mcmembership`: what lives where, the entry points and the config blocks.

## What this is

A Gradle multi-module Java 25 plugin for the Bukkit server family (SpigotMC, PaperMC,
Folia). Memberships are keyed to an account type plus an account UUID; every player's
memberships bind to the player account (`"player"`). Group `io.github.mcnaberius`,
default branch `master`, remote `MCNaberius/mcmembership`. The version lives only in
`project-version` in `gradle.properties`.

## Layout

| Path | What it holds |
|---|---|
| `api/` | `Membership`, `IMembershipDatabase`, and `account/MembershipAccountSource` (which account a player's memberships belong to). Published. |
| `common/` | `MCMembershipProvider` (cache and public operations), the backends under `database/{sqlite,mysql,postgresql,mongodb}/`, the SQL base `database/jdbc/AbstractJdbcMembershipDatabase`, and the central-server backend `MCMembershipCentral` in `io.github.mcnaberius.mcmembership.common.central` (`CentralMembershipJson` is the wire shape; the transport is the MCLibs `CentralHttpClient`). Published. |
| `tools/` | Pure-Java AI tools: `MembershipTools` (the list and the category), `AbstractMembershipTool`, `GetMyMembershipsTool`, `CheckMyMembershipTool`, `MembershipToolPort`. Shaded by the engine, not published. |
| `bukkit/` | `MCMembershipPlugin` (lifecycle and wiring), `MCMembershipPlayerListener` (join warms, quit evicts), `database/MembershipDatabaseFactory` (`database.type` to backend), `commands/` (`MembershipCommand`, `MembershipPermissions`), `gui/`, `agents/BukkitMembershipToolPort`, `config/MembershipTypeTextures`. Published. |
| `platforms/engine` | `plugin.yml`, `config.yml` and the one distributed jar. |
| `wiki/` | Human documentation, `wiki/information/`, `wiki/environments/`, release changelogs in `wiki/logs/`. |
| `.agents/` | The agent docs. |
| `.claude/CLAUDE.md` | Imports `../AGENTS.md` so Claude Code reads the same entry file. |
| `.devcontainer/` | Java 25 and Gradle dev container. |

`gradle.properties` carries the project identity (`project-group`, `git-org-name`,
`git-repository`) and `project-version`.

## Entry points

* **Runtime:** `MCMembershipPlugin` in `bukkit`, the same class on every server: config
  load, database construction, provider creation, account binding, `/membership`
  registration, AI tool registration and cache prune scheduling.
* **For other plugins:** `MCMembershipProvider`, reached through the plugin instance, plus
  `getAccountSource()` for the account type and UUID this server keys by. The compile
  surface is the `api` module.
* **Descriptor:** `platforms/engine/src/main/resources/plugin.yml`, expanded at build time
  with `name`, `version`, `group`. It declares `depend: [MCLibs]`, `softdepend: [MCAgents, MCMultiverse,
  MCRealm]`, `folia-supported: true`, the `membership` command, the
  `mcnaberius.mcmembership.*` permission nodes, and the JDBC and Mongo drivers under
  `libraries`.

## Config blocks

`platforms/engine/src/main/resources/config.yml` has `types` (head texture per membership type),
`database` (`type` plus one section per backend), `central_server`, `cache`
(`prune_interval_minutes`) and `agents` (one key per modality plus `token`, `global` by
default). The full reference for humans is
`wiki/information/configuration.md`.

## Related

- [[module-boundaries|Module Boundaries]]: modules, dependency direction, MCLibs and MCAgents
- [[gradle-build|Gradle Build and Test]]: commands, credentials, tests
- [[publishing|Publishing]]: published libraries and the jar
- [[membership-model|The Membership Model]]: account keys, expiry, cache
- [[repository-conventions|Repository Conventions]]: code conventions and what must not be introduced
