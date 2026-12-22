---
name: 2026-12-22 Optimize Plugin
description: Task record for building MCMembership with build-logic 0.3.0 from one platform module, taking shared code from MCLibs, and fixing expiry and schema creation; closes with release 3.0.0.
tags:
  - agents/history
  - area/build
date: 2026-12-22
---

# Optimize Plugin

**Status:** done, merged through release 3.0.0

## Goal

Less code to maintain with the same behaviour: the build comes from the convention plugin, one platform module is left, and code other MCEngine family plugins also carry comes from the MCLibs plugin.

## Tasks

| # | Title | Branch | Scope |
|---|---|---|---|
| 1 | Build with the convention plugin only | `build/convention-plugin` | Gradle files, `platforms/` |
| 2 | Use MCLibs for shared code and merge duplicates | `refactor/single-responsibility` | every module, `config.yml`, `plugin.yml` |
| 3 | Never report an expired membership from the cache | `fix/membership-expiry` | `common` |
| 4 | Create the schema on every start and report failures | `fix/schema-init` | `common`, `bukkit` |
| 5 | Release 3.0.0 | `release/3.0.0` | version, changelog, human docs |

## Progress

### Task 1: build/convention-plugin

- `io.github.mcengine.build-logic` 0.3.0 comes from the Gradle Plugin Portal and supplies what `api`, `bukkit` and `platforms/engine` configured before; those build files are gone.
- `platforms/spigotmc`, `platforms/papermc` and `platforms/foliamc` are gone. Only the engine jar was ever shipped. `FoliaPlatformScheduler` moved to `platforms/engine`.
- `exportJar`, `ENGINE_PLUGIN_JAR_PATH` and the unused version catalog are gone; the GitHub release ships the jar.
- `./gradlew build` passes, and the engine jar holds the same resources and classes as before apart from the removed entry points.

### Task 2: refactor/single-responsibility

- MCLibs replaces the tool mirror and its reflective adapter, `MCAgentsToolRegistrar`, `MCAgentsGlobal`, `AgentsSettings`, the schedulers, `SkullTextures`, `SharedAccounts` with its schema files, `AccountTypes` and `CentralHttpClient`: [[0007-shared-code-from-mclibs]]. The `accounts` statements in MCLibs are byte-identical to the ones deleted here.
- One entry point is left, `MCMembershipPlugin` in `bukkit`; `platforms/engine` holds only resources and the test of `plugin.yml`.
- `MCMembershipManager` is folded into `MCMembershipProvider`, which only forwarded to it, and the unused `hasActiveMembership` is gone.
- The three SQL dialects share one schema creation, and archiving is one `INSERT ... SELECT`.
- The `license` key, which was only logged, and the legacy `agents.model` key are gone. Commands, permission nodes, messages, tables and every other setting are unchanged.

### Task 3: fix/membership-expiry

- `getAccountMemberships` filters what it reads from the cache by `endedTime`, so an expired membership is not reported until the next prune any more. `MCMembershipProviderTest` covers it.
- A prune between the two cache reads could complete the future with null; the cache is read once now.

### Task 4: fix/schema-init

- `MCMembershipMySQL` accepts error 1061 (duplicate key name) when it creates its index. It checked for SQL state `42S11`, which MySQL does not use for this, so schema creation failed on every start after the first. `MCMembershipMySQLTest` covers it with a mocked statement.
- The backends no longer start `initialize()` in their constructors, where the future was dropped. `MCMembershipPlugin` waits for it once, and a failure is logged, closes the pool and disables the plugin.
- `MCMembershipSQLite` reads `updated_at` as UTC, the zone `CURRENT_TIMESTAMP` writes. `ended_time` is written and read in the server's time zone and stays that way, so stored rows keep their meaning.

### Task 5: release/3.0.0

- `project-version` is 3.0.0, with `wiki/logs/3/0/0/CHANGELOG.md`. A major version: the plugin needs MCLibs, and classes of the published libraries are gone.
- `wiki/information/api.md` names 3.0.0; it still named 1.7.0.
- `./gradlew build` passes. Not run on a live server or against MySQL, PostgreSQL or MongoDB.
