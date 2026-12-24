---
name: add-database-backend
description: Add an IMembershipDatabase storage backend with its driver, database.type branch, config block and test.
metadata:
  tags: agents/skill area/storage
  related: "membership-model module-boundaries"
  updated: "2026-12-24"
---

# Add a Database Backend

Four backends exist: SQLite (default), MySQL, PostgreSQL, and MongoDB. A fifth is added the
same way, and the contract it implements is `IMembershipDatabase` in `api`.

## When to Use

- A new `database.type` value backed by `IMembershipDatabase` is needed.

## 1. Implement the contract

Create `common/src/main/java/io/github/mcnaberius/mcmembership/common/database/{name}/MCMembership{Name}.java`
implementing every method of `IMembershipDatabase`:

| Method | Obligation |
|---|---|
| `initialize()` | Create tables or collections if absent. Idempotent. The plugin calls it once at startup, never the constructor, and a failure disables the plugin. |
| `close()` | Release the pool or client. |
| `addOrUpdateMembership(accountType, accountUuid, type, endedTime)` | Upsert; a null `endedTime` means permanent. |
| `getMembership(accountType, accountUuid, type)` | An `Optional`, empty when absent. |
| `getActiveMemberships(accountType, accountUuid)` | Active rows only. |
| `archiveMembership(accountType, accountUuid, type)` | Move to the archive store, remove from active. |

Every method returns a `CompletableFuture` and must never block the server thread. The
account key is always the **pair** `(accountType, accountUuid)` — never the account UUID
alone, because the type namespace is open: a clan plugin stores under `clan`. Never list the
known types. A null `endedTime` never expires, and archived rows are kept.

For a SQL store, extend `database/jdbc/AbstractJdbcMembershipDatabase` instead of
implementing the contract from scratch: pass it a HikariCP `DataSource`, the MCLibs
`SharedAccounts` dialect and the time column type, then supply `upsertSql()`. The base
creates the tables, inserts the account into `accounts` before every write, and runs the
reads and the archive transaction. Override `createIndex` when the store has no
`CREATE INDEX IF NOT EXISTS`, and the time-column hooks (`writeEndedTime`, `readInstant`)
only when it has no SQL timestamp type, as `MCMembershipSQLite` does.

## 2. Declare the driver

* MCLibs (`MCEngine/plugin-libs`): a driver its `plugin.yml` does not list yet goes there first,
  and MCLibs is released. Miss this and the backend fails at runtime with a missing driver while
  compiling cleanly. Never add a `libraries` block to the `plugin.yml` of this repository.
* `common/build.gradle`: add the driver as `compileOnly`, at the version MCLibs lists, only when
  the code names one of its types. A JDBC driver is named by a string and needs no entry.

## 3. Wire the selection

In `bukkit/database/MembershipDatabaseFactory.create()`, add a branch for the new
`database.type` value, reading its settings from its own `ConfigurationSection`. Keep the
existing shape: an unsupported type logs `Unsupported database type: …` and shuts the
plugin down rather than silently starting without storage.

## 4. Add the config block

Add the section to `platforms/engine/src/main/resources/config.yml`.

## 5. Verify

* `./gradlew build` passes (needs `GITHUB_ACTOR` and `GITHUB_TOKEN`).
* A test covers the new backend's mapping and expiry handling, in the style of
  `MembershipCacheTest` and `MCMembershipSQLiteSharedAccountsTest`.
* The plugin still enables with `database.type: sqlite` untouched — the default must not
  change as a side effect.

## 6. Propagate

In the same commit: `.agents/architecture/repository-map.md`,
`wiki/information/architecture.md`,
`wiki/information/configuration.md`,
and the database list in `README.md`.

## Related

- [[membership-model|The Membership Model]]
- [[module-boundaries|Module Boundaries]]
