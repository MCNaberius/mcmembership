---
name: 2026-11-14 Shared Accounts
description: Record of registering every membership account in the shared accounts table and soft depending on MCMultiverse and MCRealm.
tags:
  - agents/history
  - area/common
date: 2026-11-14
---

# 2026-11-14 Shared Accounts

**Status:** done, merged through release 2.1.0

## Goal

MCMultiverse and MCRealm keep a shared `accounts` table that every plugin keyed by
`account_type` + `account_uuid` can register its accounts in. MCMembership creates the same
table with the same statement, registers an account before it writes a membership for it,
and points `memberships` and `archived_memberships` at it. Every `plugin.yml` soft depends
on MCMultiverse and MCRealm, so when either is installed it loads first and creates the
table.

## Objective

* `accounts` is created with the shared statement for SQLite, MySQL and PostgreSQL, byte
  for byte; a unit test pins the SHA-256 of each.
* An account is inserted into `accounts` if missing before a membership is written for it.
* `memberships` and `archived_memberships` use the shared column types for `account_type`
  and `account_uuid`, with a composite foreign key to `accounts`.
* MongoDB registers accounts in an `accounts` collection with the same fields.
* The central backend is untouched; `account_property` is not created.
* `softdepend: [MCAgents, MCMultiverse, MCRealm]` on every platform.
* The build passes; the chain merges in order and Publish and Release are green.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Version | `2.1.0`: the schema changes, the API does not. |
| Old `VARCHAR(100)` account type columns | Replaced by the shared types, with no migration: nothing is in production. |
| PostgreSQL `UUID` columns | The JDBC URL sets `stringtype=unspecified`, so bound strings are typed by the server and every statement stays shared. |
| `ON DELETE` on the foreign keys | None (the default restrict): deleting an account must not delete memberships or their archive. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Task record | `plan/shared-accounts` | #52 |
| 2 | Shared accounts table | `feat/shared-accounts` | #53 |
| 3 | Soft depend on MCMultiverse and MCRealm | `chore/softdepend-universe` | #54 |
| 4 | Release | `release/2.1.0` | #55 |

## Progress

### Task 1, plan/shared-accounts

* Added this record and its memory index row.
* Next: task 2 creates the shared table.

### Task 2, feat/shared-accounts

* `schema/accounts/{sqlite,mysql,postgresql}.sql` hold the shared statement byte for byte;
  `SharedAccountsTest` pins their SHA-256.
* `SharedAccounts` creates the table and inserts an account if missing;
  `AbstractJdbcMembershipDatabase` defines `memberships` and `archived_memberships` with the
  shared account types and a foreign key, and registers the account before every upsert.
* MongoDB registers accounts in an `accounts` collection with a unique index.
* `wiki/information/architecture.md`, `.agents/wiki/domain/membership-model.md` and
  `.agents/wiki/sop/adding-a-database-backend.md` describe the shared table.
* Local checks: the build passes; the PostgreSQL backend also ran against a local
  PostgreSQL 16. MySQL had no local server.
* Next: task 3 adds the soft depends.

### Task 3, chore/softdepend-universe

* Every `plugin.yml` soft depends on `[MCAgents, MCMultiverse, MCRealm]`, and the four
  descriptor tests assert that line.
* `wiki/information/{architecture,requirements}.md`, `wiki/environments/setup.md` and
  `.agents/wiki/context/repository-map.md` show the new list.
* Next: task 4 cuts 2.1.0.

### Task 4, release/2.1.0

* Set `project-version=2.1.0` and added `wiki/logs/2/1/0/CHANGELOG.md`, listed in the logs
  index.
* The chain merges in order #52 to #55; merging #55 runs Publish, then Release.
