---
name: Project Status
description: Current state of the mcmembership repository, including implemented capabilities, build and test health, and versions, as last verified.
tags:
  - agents/state
updated: 2026-12-28
---

# Project Status

> [!abstract] Snapshot
> mcmembership builds MCMembership `4.6.0`, an account-keyed membership plugin with one universal jar for SpigotMC, PaperMC and Folia. It needs the MCLibs plugin.

## Implemented Capabilities

- Skills for plugin developers under `skills/`: complete
- One API file, `MCMembershipProvider`, registered with `ServicesManager`: complete, see [[0008-one-api-file]]
- Memberships keyed by account type and UUID, with expiry and an archive store: complete, see [[membership-model]]
- Storage backends SQLite, MySQL, PostgreSQL, MongoDB and the central server backend: complete, see [[module-boundaries]]
- Shared `accounts` table referenced by both membership tables: complete, see [[0005-reference-shared-accounts-table]]
- `/membership` command and GUI: complete, see [[repository-map]]
- Read-only MCAgents tools (`GetMyMembershipsTool`, `CheckMyMembershipTool`) with one permission node each: complete, see [[0004-permission-node-per-tool]]
- Publish and Release GitHub workflows: complete, see [[release-workflows]]
- `/membership version check` and one check after every server start, through `PluginVersions` of MCLibs.
- `/membership ask` and `/membership chat`, and settings in the database of MCLibs: complete, see [[0010-settings-from-mclibs]]
- `/membership log`, and every change in the event and audit log of MCLibs: complete, see [[2026-12-28-event-and-audit-log]]

## Build and Test Health

| Check | Command | Last Result | Verified |
|-------|---------|-------------|----------|
| Build and tests | `./gradlew build` | passed | 2026-12-28 |

## Versions and Environment

- `project-version=4.6.0` in `gradle.properties`.
- Java 25 toolchain from the convention plugin applied in `build.gradle`; see [[gradle-build]].
- Server API, set by the convention plugin: `spigot-api` `26.4-R0.1-SNAPSHOT` for `bukkit`.
- Tests: JUnit `6.1.3`, set by the convention plugin.
- Shared code from MCLibs `0.14.0` (`compileOnly`, `depend`): see [[module-boundaries]].
- HikariCP and the database drivers come from MCLibs `0.14.0`.

## Last Change

- [[2026-12-28-event-and-audit-log|Event and Audit Log]]
