---
name: Project Status
description: Current state of the mcmembership repository, including implemented capabilities, build and test health, and versions, as last verified.
tags:
  - agents/state
updated: 2026-12-24
---

# Project Status

> [!abstract] Snapshot
> mcmembership builds MCMembership `4.0.0`, an account-keyed membership plugin with one universal jar for SpigotMC, PaperMC and Folia. It needs the MCLibs plugin.

## Implemented Capabilities

- Skills for plugin developers under `skills/`: complete
- One API file, `MCMembershipProvider`, registered with `ServicesManager`: complete, see [[0008-one-api-file]]
- Memberships keyed by account type and UUID, with expiry and an archive store: complete, see [[membership-model]]
- Storage backends SQLite, MySQL, PostgreSQL, MongoDB and the central server backend: complete, see [[module-boundaries]]
- Shared `accounts` table referenced by both membership tables: complete, see [[0005-reference-shared-accounts-table]]
- `/membership` command and GUI: complete, see [[repository-map]]
- Read-only MCAgents tools (`GetMyMembershipsTool`, `CheckMyMembershipTool`) with one permission node each: complete, see [[0004-permission-node-per-tool]]
- Publish and Release GitHub workflows: complete, see [[release-workflows]]

## Build and Test Health

| Check | Command | Last Result | Verified |
|-------|---------|-------------|----------|
| Build and tests | `./gradlew build` | passed | 2026-12-24 |

## Versions and Environment

- `project-version=4.0.0` in `gradle.properties`.
- Java 25 toolchain from the convention plugin applied in `build.gradle`; see [[gradle-build]].
- Server APIs, set by the convention plugin: `spigot-api` `26.3-R0.1-SNAPSHOT` for `bukkit`, `folia-api` `26.3.build.5-alpha` for `platforms/engine`.
- Tests: JUnit `6.1.2`, set by the convention plugin.
- Shared code from MCLibs `0.1.0` (`compileOnly`, `depend`): see [[module-boundaries]].
- Runtime libraries in `plugin.yml`: `HikariCP 7.0.2`, `mysql-connector-j 9.7.0`, `postgresql 42.7.11`, `mongodb-driver-sync 5.7.0`.

## Last Change

- [[2026-12-24-provider-api|One API File and Skills]]
