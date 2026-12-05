---
name: Repository Map
description: Orientation for MCMembership, covering what lives where, the entry points, the config blocks, and where each detailed rule lives.
---

# Repository Map

The "where is what" page. The rules behind each convention live in the files linked from
[`../../index/agents-index.md`](../../index/agents-index.md).

## What this is

A Gradle multi-module Java 25 plugin for the Bukkit server family (SpigotMC, PaperMC,
Folia). Memberships are keyed to an account type plus an account UUID; every player's
memberships bind to the player account (`"player"`). Group `io.github.mcnaberius`,
default branch `master`, remote `MCNaberius/mcmembership`. The version lives only in
`project-version` in `gradle.properties`.

## Layout

| Path | What it holds |
|---|---|
| `api/` | `Membership`, `AccountTypes`, `IMembershipDatabase`, and `account/MembershipAccountSource` (which account a player's memberships belong to). Published. |
| `common/` | `MCMembershipManager` (cache and state), `MCMembershipProvider`, the backends under `database/{sqlite,mysql,postgresql,mongodb}/`, the SQL base `database/jdbc/AbstractJdbcMembershipDatabase` with `SharedAccounts` (the shared `accounts` table), and the central-server backend `MCMembershipCentral` in `io.github.mcnaberius.mcmembership.common.central` (`CentralHttpClient` transport, `CentralMembershipJson` wire shape). Published. |
| `tools/` | Pure-Java MCAgents AI tools: `PluginTool`, `AbstractMembershipTool`, `GetMyMembershipsTool`, `CheckMyMembershipTool`, `ToolCaller`, `MembershipToolPort`, `MCAgentsToolAdapter`. Shaded by the engine, not published. |
| `bukkit/` | `AbstractMCMembershipPlugin` (lifecycle and wiring, `bindAccountSource()`), `MembershipAccountBinder`, `MCMembershipPlayerListener` (join warms, quit evicts), `database/MembershipDatabaseFactory` (`database.type` to backend), `commands/` (`MembershipCommand`, `MembershipPermissions`), `gui/`, `agents/` (`MCAgentsToolRegistrar`, `BukkitMembershipToolPort`, `MCAgentsGlobal`), `scheduler/`, `util/SkullTextures`, `config/` (`MembershipTypeTextures`, `AgentsSettings`). Published. |
| `platforms/spigotmc`, `platforms/papermc` | Entry point installing `BukkitPlatformScheduler`. Thin, bundled. |
| `platforms/foliamc` | Entry point installing `scheduler/FoliaPlatformScheduler`. Thin, bundled. |
| `platforms/engine` | `MCMembershipEnginePlugin`: flavour detection, scheduler installation, and the shading that builds the one distributed jar. |
| `wiki/` | Human documentation, routed from [`../../index/project-wiki-index.md`](../../index/project-wiki-index.md). |
| `.agents/` | This agent set: rules, indexes, agent wiki, skills (`.agents/skills/`), memory. |
| `.claude/CLAUDE.md` | Imports `../AGENTS.md` so Claude Code reads the same entry file. |
| `.devcontainer/` | Java 25 and Gradle dev container. |

`gradle.properties` carries the project identity (`project-group`, `git-org-name`,
`git-repository`) and `project-version`.

## Entry points

* **Runtime:** `MCMembershipEnginePlugin` in the universal jar. It detects the flavour,
  then runs the shared bootstrap in `AbstractMCMembershipPlugin`: config load, database
  construction, manager and provider creation, account binding, `/membership`
  registration, MCAgents tool registration and cache prune scheduling.
* **Per platform:** `MCMembershipPlugin` in each `platforms/*` module, a
  `createScheduler()` override and nothing else.
* **For other plugins:** `MCMembershipProvider`, reached through the plugin instance, plus
  `getAccountSource()` for the account type and UUID this server keys by. The compile
  surface is the `api` module.
* **Descriptor:** `platforms/engine/src/main/resources/plugin.yml`, expanded at build time
  with `name`, `version`, `group`. It declares `softdepend: [MCAgents, MCMultiverse,
  MCRealm]`, `folia-supported: true`, the `membership` command, the
  `mcnaberius.mcmembership.*` permission nodes, and the JDBC and Mongo drivers under
  `libraries`.

## Config blocks

`config.yml` (the engine's copy ships) has `types` (head texture per membership type),
`database` (`type` plus one section per backend), `central_server`, `cache`
(`prune_interval_minutes`) and `agents` (one key per modality plus `token`, `global` by
default). The full reference for humans is
[`../../../wiki/information/configuration.md`](../../../wiki/information/configuration.md).

## Where the detail lives

| Subject | File |
|---|---|
| Code conventions and what must not be introduced | [`../../rules/repository.md`](../../rules/repository.md) |
| Modules, dependency direction, compile scopes | [`../../rules/module-boundaries.md`](../../rules/module-boundaries.md) |
| MCAgents binding and platform detection | [`../../rules/reflection-integration.md`](../../rules/reflection-integration.md) |
| Commands, credentials, tests | [`../../rules/build-and-test.md`](../../rules/build-and-test.md) |
| Published libraries and the jar | [`../../rules/publishing.md`](../../rules/publishing.md) |
| Account keys, expiry, cache | [`../domain/membership-model.md`](../domain/membership-model.md) |
