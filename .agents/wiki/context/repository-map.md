---
name: agent-wiki-context-repository-map
description: Orientation for MCMembership — what lives where, the commands that work, the entry points, and the gotchas that bite first.
---

# Repository Map

Read this before touching anything. It is the "where is what" page; the reasoning behind
each convention lives in [`../../rules/repository.md`](../../rules/repository.md) and the
rules it links.

## What this is

A Gradle multi-module Java 25 plugin for the Bukkit server family (SpigotMC, PaperMC,
Folia). Memberships are keyed to an account type plus an account UUID. **MCIdentity is
optional**: with it the binding is the active identity (`"identity"`), without it the player
account (`"player"`), decided once at enable time. Group `io.github.mcnaberius`, version
`1.3.0`, default branch `master`, remote `MCNaberius/mcmembership`.

## Layout

| Path | What it holds |
|---|---|
| `api/` | Interfaces and models — `Membership`, `AccountTypes`, `IMembershipDatabase`, `IdentitySource`, `IdentityBindingListener`, and `account/MembershipAccountSource` (which account a player's memberships belong to). Published. |
| `common/` | `MCMembershipManager` (cache + state), `MCMembershipProvider`, the four database backends under `database/{sqlite,mysql,postgresql,mongodb}/` (the three SQL ones extend `database/jdbc/AbstractJdbcMembershipDatabase`, which owns the shared queries and the archive transaction), and the central-server backend `MCMembershipCentral` in `io.github.mcnaberius.mcmembership.common.central` (routes; `CentralHttpClient` is the transport, `CentralMembershipJson` the wire shape). Published. |
| `tools/` | Pure-Java MCAgents AI tools — `PluginTool` (local mirror of `AITool`), `ToolCaller`, `MembershipToolPort`, `MCAgentsToolAdapter` (reflective `AITool` proxy), `GetMyMembershipsTool`, `CheckMyMembershipTool`. Depends on `api` only; shaded by the engine; not published. |
| `bukkit/` | `AbstractMCMembershipPlugin` (enable/disable lifecycle and wiring, `bindAccountSource()`), `MembershipAccountBinder` (the identity-or-player choice behind it), `database/MembershipDatabaseFactory` (`database.type` → backend), `MCMembershipIdentityListener` and `MCMembershipPlayerListener` (one per binding), `commands/MembershipCommand` and `commands/MembershipPermissions` (the permission nodes), `gui/`, `identity/MCIdentityBridge` (provider lookup) with `identity/MCIdentityEvents` (equip/unequip) and `identity/LookupFailureLog`, `agents/MCAgentsToolRegistrar`, `agents/BukkitMembershipToolPort` and `agents/MCAgentsGlobal` (the MCAgents binding), `scheduler/`, `util/SkullTextures`, `config/MembershipTypeTextures`, `config/AgentsSettings` (the `agents` block). Published. |
| `platforms/spigotmc`, `platforms/papermc` | Entry point installing `BukkitPlatformScheduler`. Thin, bundled. |
| `platforms/foliamc` | Entry point installing `FoliaPlatformScheduler` (`scheduler/FoliaPlatformScheduler`). Thin, bundled. |
| `platforms/engine` | `MCMembershipEnginePlugin` — flavour detection, scheduler installation, and the shading that builds the one distributed jar. |
| `wiki/` | Human documentation. Routed from `.agents/index/project-wiki-index.md`. |
| `.agents/` | This instruction set — rules, indexes, agent wiki, memory. |
| `.claude/` | Claude Code configuration. `CLAUDE.md` is an **import of `../AGENTS.md`**, never a copy — Claude Code reads `CLAUDE.md` and not `AGENTS.md`, so the import keeps both on one file. |
| `.devcontainer/` | Java 25 + Gradle dev container. |

`gradle/libs.versions.toml` is the version catalog; `gradle.properties` carries the project
identity (`project-group`, `git-org-name`, `git-repository`) and `project-version`.

## Commands

| Purpose | Command |
|---|---|
| Build and test everything | `./gradlew build` |
| Tests only | `./gradlew test` |
| One module | `./gradlew :common:test` |
| The distributed jar | `./gradlew :platforms:engine:shadowJar` |
| Publish the three libraries | `./gradlew publish` (needs `GITHUB_ACTOR` + `GITHUB_TOKEN`) |

No credentials are needed to build. Details and the pre-commit checklist:
[`../../rules/build-and-test.md`](../../rules/build-and-test.md).

## Entry points

* **Runtime:** `MCMembershipEnginePlugin` in the universal jar. It detects the flavour, then
  runs the shared bootstrap in `AbstractMCMembershipPlugin` — config load, database
  construction from `database.type` (`MembershipDatabaseFactory`), `MCMembershipManager` and `MCMembershipProvider`
  creation, account binding (`bindAccountSource()`, delegating to `MembershipAccountBinder`), `/membership` registration, cache prune
  scheduling.
* **Per-platform:** `MCMembershipPlugin` in each `platforms/*` module — a `createScheduler()`
  override and nothing else.
* **For other plugins:** `MCMembershipProvider`, reached through the plugin instance, plus
  `getAccountSource()` for the account type and UUID this server keys by. The compile surface
  is the `api` module.
* **Descriptor:** `platforms/engine/src/main/resources/plugin.yml`, expanded at build time
  with `name`, `version`, `group`; declares `softdepend: [MCIdentity, MCAgents]`, `folia-supported:
  true`, the `membership` command, its `mcnaberius.mcmembership.*` permission nodes, and the JDBC/Mongo drivers as server `libraries`.

## Generated paths — never edit, never commit

`build/`, `**/build/`, `.gradle/`, and the universal jar exported to the repository root
`build/` directory by the engine's `exportJar` task (also copied to
`ENGINE_PLUGIN_JAR_PATH` when set). All git-ignored.

## Gotchas

* **The platform APIs are mutually exclusive.** `spigot-api`, `paper-api`, and `folia-api`
  share one Gradle capability. `bukkit` compiles against `spigot-api`; the engine and
  `foliamc` against `folia-api`. Adding a second to a module breaks resolution.
* **MCIdentity is never compiled against, and never required.** Only the `identity/` package —
  `MCIdentityBridge` and `MCIdentityEvents` — names it, reflectively, and the descriptors declare it `softdepend` — a hard `depend` would stop a
  server without it loading the plugin at all. Adding the artifact reintroduces a credential
  requirement at build time —
  [`../../rules/reflection-integration.md`](../../rules/reflection-integration.md).
* **MCAgents is never compiled against, and never required.** `MCAgentsToolRegistrar` binds
  `MCAgents#getProvider()`, `io.github.mcpaimon.mcagents.tools.AITool`, and the provider's
  `registerTool(AITool)` / `registerCategory(String, String)` by name; `MCAgentsToolAdapter`
  reads `accountType()` / `accountUuid()` off `AIAccount`. A miss logs one warning.
  `MCAgentsGlobal` resolves `global` in the `agents` block by calling the plugin's
  `getAgentsModel()` / `getAgentsToken()` (MCAgents 6.2.0), or the provider's
  `getDefaultModel()` / `getServerApiKey()` on older releases, on every call; a miss is blank.
* **The account binding is decided once.** `bindAccountSource()` picks identity or player at
  enable time and registers exactly one cache listener. Nothing downstream re-tests for
  MCIdentity or switches over account types; it reads `accountType()` off the source.
* **Shared modules are `compileOnly` outside the engine.** The engine shades each exactly
  once; switching a scope duplicates classes in the jar.
* **`compileOnly` does not reach the test classpath.** Modules re-declare what tests need as
  `testImplementation` — follow that, do not widen the main scope.
* **The configuration cache is on.** Capture values at configuration time; a task action
  that touches `project` fails the build.
* **`plugin.yml` and `config.yml` are de-duplicated during shading.** Only the engine's own
  copies survive; a resource added elsewhere will not ship.
* **Detection order matters.** Folia → Paper → Spigot, most specific first, because each is
  a superset of the next.

## Shared instruction set

Resolved through the `lxagents-agents-base` MCP connector, never vendored. Route from
[`../../index/root-index.md`](../../index/root-index.md).
