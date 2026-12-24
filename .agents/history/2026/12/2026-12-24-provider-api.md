---
name: 2026-12-24 One API File
description: Task record for moving the packages to io.github.mcnaberius.mcmembership, holding the whole API in MCMembershipProvider and adding agent skills.
tags:
  - agents/history
  - area/api
date: 2026-12-24
---

# One API File and Skills

**Status:** done on local branches, not pushed

## Goal

The owner wants one API class per plugin, package names that hold the repository name, and skills that each stand alone.

## Tasks

| # | Title | Branch |
|---|---|---|
| 1 | Packages and the one API file | `refactor/provider-api` |
| 2 | Skills | `docs/agent-skill` |

## Progress

### Task 1: refactor/provider-api

- Java packages are `io.github.mcnaberius.mcmembership.*`. Permissions, tables, config keys and Maven coordinates did not change.
- `MCMembershipProvider` only delegates, see [[0008-one-api-file]]. It is registered with `ServicesManager`.
- Removed `MCMembershipPlugin.getProvider()`, `getAccountSource()`, and the provider's `pruneExpired()` and `shutdown()`.
- Added `accountType()`, `accountsReady()` and `accountUuid(UUID)` to the provider.

### Task 2: docs/agent-skill

- Three user skills under `skills/`, their Java examples compiled against the built `api` and `common` jars.
- Added `add-provider-function` and `build-and-test`. The other repository skills now stand alone.
