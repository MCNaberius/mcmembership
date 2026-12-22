---
name: 2026-12-22 Optimize Plugin
description: Task record for building MCMembership with build-logic 0.3.0 from one platform module, taking shared code from MCLibs, and fixing expiry and schema creation; closes with release 3.0.0.
tags:
  - agents/history
  - area/build
date: 2026-12-22
---

# Optimize Plugin

**Status:** in progress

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
