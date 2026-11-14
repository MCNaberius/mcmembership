---
name: memory-task-shared-accounts
description: Record of registering every membership account in the shared accounts table and soft depending on MCMultiverse and MCRealm.
---

# Task, Shared Accounts

**Status:** in progress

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
| 1 | Task record | `plan/shared-accounts` | |
| 2 | Shared accounts table | `feat/shared-accounts` | |
| 3 | Soft depend on MCMultiverse and MCRealm | `chore/softdepend-universe` | |
| 4 | Release | `release/2.1.0` | |

## Progress

### Task 1, plan/shared-accounts

* Added this record and its memory index row.
* Next: task 2 creates the shared table.
