---
name: Project Status
description: Current state of the mcmembership repository, including implemented capabilities, build and test health, and versions, as last verified.
tags:
  - agents/state
updated: 2027-01-02
---

# Project Status

> [!abstract] Snapshot
> mcmembership builds MCMembership `5.1.1`, an account-keyed membership plugin with one universal jar for SpigotMC, PaperMC and Folia. It needs the MCLibs plugin.

## Implemented Capabilities

- Skills for plugin developers under `skills/`: complete
- One API file, `MCMembershipProvider`, registered with `ServicesManager`: complete, see [[0008-one-api-file]]
- Memberships keyed by account type and UUID, with expiry and a history of every time a title was given: complete, see [[membership-model]]
- Storage backends SQLite, MySQL, PostgreSQL, MongoDB and the central server backend: complete, see [[module-boundaries]]
- Shared `accounts` table referenced by both membership tables: complete, see [[0005-reference-shared-accounts-table]]
- `/membership` command and GUI: complete, see [[repository-map]]
- Titles in `membership_titles` with `/membership` subcommands: complete, see [[membership-model]]
- MCAgents tools for own memberships and for titles, with one permission node each: complete, see [[0004-permission-node-per-tool]]
- Publish and Release GitHub workflows: complete, see [[release-workflows]]
- `/membership version check` and one check after every server start, through `PluginVersions` of MCLibs.
- `/membership ask` and `/membership chat`, and settings in the database of MCLibs: complete, see [[0010-settings-from-mclibs]]
- `/membership log`, and every change in the event and audit log of MCLibs: complete, see [[2026-12-28-event-and-audit-log]]

## Build and Test Health

| Check | Command | Last Result | Verified |
|-------|---------|-------------|----------|
| Build and tests | `./gradlew build` | passed | 2026-12-28 |
| Compile and tests on Java 21, Paper 1.21 API | local script | passed | 2027-01-02 |

## Versions and Environment

- `project-version=5.1.1` in `gradle.properties`.
- Java 25 toolchain from the convention plugin applied in `build.gradle`; see [[gradle-build]].
- Server API, set by the convention plugin: `spigot-api` `26.4-R0.1-SNAPSHOT` for `bukkit`.
- Tests: JUnit `6.1.3`, set by the convention plugin.
- Shared code from MCLibs `0.18.0` (`compileOnly`, `depend`): see [[module-boundaries]].
- HikariCP and the database drivers come from MCLibs `0.18.0`.

## Last Change

- [[2027-01-02-title-lookup|Title Lookup as People Write It]]
- [[2027-01-02-readable-end-times|Readable End Times and Give New Title]]
