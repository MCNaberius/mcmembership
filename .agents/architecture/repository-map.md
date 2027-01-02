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
updated: 2026-12-26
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
| `api/` | `Membership`, `Title`, `IMembershipDatabase`, and `account/MembershipAccountSource` (which account a player's memberships belong to). Published. |
| `common/` | `MCMembershipProvider` (the one API file, delegates only), `MembershipCache`, `MembershipChanges`, `Titles` (title rules), `MembershipTerm` (durations), the backends under `database/{sqlite,mysql,postgresql,mongodb}/`, the SQL base `database/jdbc/AbstractJdbcMembershipDatabase`, and the central-server backend `MCMembershipCentral` in `io.github.mcnaberius.mcmembership.common.central` (`CentralMembershipJson` is the wire shape; the transport is the MCLibs `CentralHttpClient`). Published. |
| `tools/` | Pure-Java AI tools: `MembershipTools` (the list and the category), `AbstractMembershipTool`, `GetMyMembershipsTool`, `CheckMyMembershipTool`, `MembershipToolPort`, `TitleTools`, `ActionTool`, `MembershipActions` (what the title commands and tools do). Bundled into the server jar, not published. |
| `bukkit/` | `MCMembershipLifecycle` (lifecycle and wiring), `MCMembershipPlayerListener` (join warms, quit evicts), `database/MembershipDatabaseFactory` (`database.type` to backend), `BukkitMembershipActions`, `commands/` (`MembershipCommand`, `TitleCommands`, `MembershipPermissions`), `gui/`, `agents/BukkitMembershipToolPort`. Published. Holds `plugin.yml`, and builds the server jar. |
| `wiki/` | Human documentation, `wiki/information/`, `wiki/environments/`, release changelogs in `wiki/logs/`. |
| `.agents/` | The agent docs. |
| `.claude/CLAUDE.md` | Imports `../AGENTS.md` so Claude Code reads the same entry file. |
| `.devcontainer/` | Java 25 and Gradle dev container. |

`gradle.properties` carries the project identity (`project-group`, `git-org-name`,
`git-repository`) and `project-version`.

## Entry points

* **Runtime:** `MCMembershipLifecycle` in `bukkit`, the same class on every server: config
  load, database construction, provider creation, account binding, `/membership`
  registration, AI tool registration and cache prune scheduling.
* **For other plugins:** `MCMembershipProvider`, loaded from Bukkit's `ServicesManager`.
  The compile surface is the `api` and `common` modules.
* **Descriptor:** `bukkit/src/main/resources/plugin.yml`, expanded at build time
  with `name`, `version`, `group`. It declares `depend: [MCLibs]`, `softdepend: [MCAgents, MCMultiverse,
  MCRealm]`, `folia-supported: true`, the `membership` command and the
  `mcnaberius.mcmembership.*` permission nodes. It has no `libraries` block: MCLibs provides
  the drivers.

## Config blocks

`DefaultSettings` in `bukkit` has `default_texture` (head of a title without one),
`database` (`type` plus one section per backend), `central_server`, `cache`
(`prune_interval_minutes`). The AI key and models are shared settings of MCLibs. The full reference for humans is
`wiki/information/configuration.md`.

## Related

- [[module-boundaries|Module Boundaries]]: modules, dependency direction, MCLibs and MCAgents
- [[gradle-build|Gradle Build and Test]]: commands, credentials, tests
- [[publishing|Publishing]]: published libraries and the jar
- [[membership-model|The Membership Model]]: account keys, expiry, cache
- [[repository-conventions|Repository Conventions]]: code conventions and what must not be introduced
