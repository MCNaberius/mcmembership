---
name: 2026-10-28 Plugin Refactor and Command Permissions
description: Record of the permission audit and single-responsibility refactor, a declared node for /membership, the bootstrap, MCIdentity bridge, central backend and JDBC backends split, and the 1.6.0 release.
tags:
  - agents/history
  - area/bukkit
date: 2026-10-28
---

# 2026-10-28 Plugin Refactor and Command Permissions

*Opened on project version 1.5.0; closed on 1.6.0.*

## Goal

MCMembership is easier to read and change, and every command a normal player should not run is
guarded by a permission node declared in `plugin.yml`. Part of the cross-plugin plan
"refactor every plugin and tighten command permissions" (requested by owen, 2026-10-28).

## Objective

* Every command and subcommand is audited, with a node and a default. Player-facing commands
  keep `default: true`; admin or risky ones default to `op`.
* Every node checked in code is declared in all four `plugin.yml` files, under a
  `mcnaberius.mcmembership.*` wildcard that lists every child.
* The largest multi-responsibility classes are split, behaviour, config keys, database schemas,
  messages and the `api` module unchanged; `./gradlew build` green with tests.
* Three stacked pull requests merged in order; Publish and Release green on `1.6.0`.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Node names | `mcnaberius.mcmembership.…`, the `{org}.{plugin}` form the other plugins use. No legacy node existed to keep. |
| `/membership` | `mcnaberius.mcmembership.command.use`, default `true`: it reads only the sender's own memberships. |
| Admin node | None. No command grants, revokes, reloads, or reads another account; that is API-only. The wildcard defaults to `op`. |
| AI tools | Unchanged and unguarded: read-only, own account only, and MCAgents decides who may call tools. |
| Package roots | Left mixed (`io.github.mcnaberius.common` and `io.github.mcnaberius.mcmembership.common.central`); renaming would break the published `common` API. Reported as a finding. |
| Version | `1.6.0`: a new permission surface, no break. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Require a declared permission for /membership | `refactor/command-permissions` | #40 |
| 2 | Split oversized classes into single-responsibility files | `refactor/single-responsibility` | #41 |
| 3 | Release 1.6.0 | `release/1.6.0` | #42 |

## Entries

### Task 1 — refactor/command-permissions

Audit: the plugin registers one command, `/membership`, with no subcommands, no other
`getCommand`/`CommandMap` registration, and a display-only GUI (clicks are cancelled; the only
actions are page arrows). Nothing grants, revokes, reloads, or reads another player's data.

* `commands/MembershipPermissions` names `mcnaberius.mcmembership.command.use` and the
  `mcnaberius.mcmembership.*` wildcard once.
* `MembershipCommand` checks the node, and is also the command's `TabCompleter`, returning
  nothing instead of Bukkit's online-player list since the command takes no arguments.
* All four `plugin.yml` files put `permission:` on the command and declare both nodes; the
  engine structure test asserts every descriptor on its classpath does.
* README and `wiki/information/{configuration,overview,requirements,architecture}.md` name the
  node; `configuration.md` gains a Permissions table.

### Task 2 — refactor/single-responsibility

Four commits, behaviour unchanged (config keys, schemas, SQL, messages, `api` untouched):

* `common/database/jdbc/AbstractJdbcMembershipDatabase` — the SQLite, MySQL and PostgreSQL
  backends were near copies; the base now owns the pool, close, read/list queries, row
  mapping and the archive transaction. Each dialect keeps its pool settings, schema and
  upsert; SQLite overrides the time-column hooks for its text timestamps. MongoDB is
  untouched (different driver, nothing to share).
* `MCMembershipCentral` → routes only; `CentralHttpClient` (transport) and
  `CentralMembershipJson` (wire shape), both package-private.
* `MCIdentityBridge` → provider lookup only; `MCIdentityEvents` (equip/unequip resolution and
  forwarding) and `LookupFailureLog` (warn once), both package-private.
* `AbstractMCMembershipPlugin` 332 → 240 lines: `database/MembershipDatabaseFactory` builds
  the backend; `MembershipAccountBinder` makes the identity-or-player choice, with
  `bindAccountSource()` kept as the one call so the rules that name it stay true.

`./gradlew build` passes. Not covered by a test: the three SQL backends (no driver on the
test classpath), as before the split.

### Task 3 — release/1.6.0

Owner-approved minor bump: `project-version` 1.5.0 → 1.6.0. `wiki/logs/1/6/0/CHANGELOG.md`
records #40 and #41, with its row at the top of `.agents/index/logs-index.md`. The stale
`1.3.0` in `wiki/information/api.md` and the repository map moved to 1.6.0.
`./gradlew build` passes.

## State

**Done.** Closed on version 1.6.0. Merging `release/1.6.0` publishes it and tags `v1.6.0`.
