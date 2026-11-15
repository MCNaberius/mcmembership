# Changelog — 2.1.0

**Released:** 2026-11-15

A minor release. Every membership account is registered in `accounts`, the table
MCMembership shares with MCMultiverse, MCRealm and the other plugins keyed by
`account_type` + `account_uuid`, and MCMembership soft depends on MCMultiverse and MCRealm.

## Added

- The shared `accounts` table on SQLite, MySQL and PostgreSQL, created with the same
  statement as every plugin that shares it; a unit test pins its SHA-256 (#53).
- An `accounts` collection on MongoDB with the same fields (#53).
- `MCMultiverse` and `MCRealm` in `softdepend` on every platform (#54).

## Changed

- `memberships` and `archived_memberships` use the shared account column types
  (`VARCHAR(50)` instead of `VARCHAR(100)` for the type, `UUID` for the identifier on
  PostgreSQL) with a composite foreign key to `accounts`; an account is registered before
  every membership write (#53).
- The SQLite pool enforces foreign keys on every connection, and the PostgreSQL URL sets
  `stringtype=unspecified` (#53).

## Upgrading

Nothing is in production, so no migration is shipped: start on an empty database. The
central backend is unchanged.
