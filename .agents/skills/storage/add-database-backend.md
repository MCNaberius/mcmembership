---
name: Add a Database Backend
description: Add an IMembershipDatabase storage backend with its driver, database.type branch, config block and test.
tags:
  - agents/skill
  - area/storage
related:
  - "[[membership-model]]"
  - "[[module-boundaries]]"
updated: 2026-12-05
---

# Add a Database Backend

Four backends exist: SQLite (default), MySQL, PostgreSQL, and MongoDB. A fifth is added the
same way, and the contract it implements is `IMembershipDatabase` in `api`.

## When to Use

- A new `database.type` value backed by `IMembershipDatabase` is needed.

## 1. Implement the contract

Create `common/src/main/java/io/github/mcnaberius/common/database/{name}/MCMembership{Name}.java`
implementing every method of `IMembershipDatabase`:

| Method | Obligation |
|---|---|
| `initialize()` | Create tables or collections if absent. Idempotent. |
| `close()` | Release the pool or client. |
| `addOrUpdateMembership(accountType, accountUuid, type, endedTime)` | Upsert; a null `endedTime` means permanent. |
| `getMembership(accountType, accountUuid, type)` | An `Optional`, empty when absent. |
| `getActiveMemberships(accountType, accountUuid)` | Active rows only. |
| `archiveMembership(accountType, accountUuid, type)` | Move to the archive store, remove from active. |

Every method returns a `CompletableFuture` and must never block the server thread. The
account key is always the **pair** `(accountType, accountUuid)` — never the account UUID
alone, because the type namespace is open
([[membership-model|The Membership Model]]).

For a SQL store, extend `database/jdbc/AbstractJdbcMembershipDatabase` instead of
implementing the contract from scratch: pass it a HikariCP `DataSource` from the
constructor, then supply `dialect()` (a `SharedAccounts.Dialect`, which carries the shared
`accounts` statement and the account column types), `initialize()` (run
`SharedAccounts.create`, then `membershipsTableSql` and `archivedTableSql`, which reference
`accounts` by foreign key) and `upsertSql()`. The base inserts the account into `accounts`
before every write. Reads, listing, and the archive transaction are
shared. Override the time-column hooks (`writeEndedTime`, `readInstant`,
`readStoredEndedTime`, `writeStoredEndedTime`) only when the store has no SQL timestamp
type, as `MCMembershipSQLite` does.

## 2. Declare the driver

* `common/build.gradle`: add the driver as `compileOnly` — the server provides it at
  runtime, so it is never shaded.
* `platforms/engine/src/main/resources/plugin.yml`: add the same coordinates to
  `libraries:` so the server downloads it. Miss this and the backend fails at runtime with a
  missing driver while compiling cleanly.

## 3. Wire the selection

In `bukkit/database/MembershipDatabaseFactory.create()`, add a branch for the new
`database.type` value, reading its settings from its own `ConfigurationSection`. Keep the
existing shape: an unsupported type logs `Unsupported database type: …` and shuts the
plugin down rather than silently starting without storage.

## 4. Add the config block

Add the section to **every** `config.yml` — `platforms/engine`, `platforms/spigotmc`,
`platforms/papermc`, `platforms/foliamc` — so the defaults match wherever the file is read
from. The engine's copy is the one that ships.

## 5. Verify

* `./gradlew build` passes.
* A test covers the new backend's mapping and expiry handling, in the style of
  `MCMembershipManagerPruneTest`.
* The plugin still enables with `database.type: sqlite` untouched — the default must not
  change as a side effect.

## 6. Propagate

In the same commit: [[repository-map|Repository Map]],
`wiki/information/architecture.md`,
`wiki/information/configuration.md`,
and the database list in `README.md`.

## Related

- [[membership-model|The Membership Model]]
- [[module-boundaries|Module Boundaries]]
