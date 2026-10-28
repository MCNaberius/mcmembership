# Changelog — 1.6.0

**Released:** 2026-10-28

*`/membership` has a declared permission node, and the largest classes are split by responsibility.*

## Added

- **`mcnaberius.mcmembership.command.use`** (#40) — guards `/membership`, default `true`, so
  every player keeps the GUI until an operator revokes it. Declared with its parent
  `mcnaberius.mcmembership.*` (default `op`) in all four `plugin.yml` files, set as the
  command's `permission:`, and checked by the handler.
- An engine structure test asserting every `plugin.yml` declares the nodes (#40).

## Changed

- `/membership` tab-completes nothing instead of online player names; it takes no
  arguments (#40).
- The SQLite, MySQL and PostgreSQL backends share `AbstractJdbcMembershipDatabase` for their
  queries and archive transaction; schemas and SQL are unchanged (#41).
- `MCMembershipCentral`, `MCIdentityBridge` and `AbstractMCMembershipPlugin` are split into
  single-responsibility classes — `CentralHttpClient`, `CentralMembershipJson`,
  `MCIdentityEvents`, `LookupFailureLog`, `MembershipDatabaseFactory`,
  `MembershipAccountBinder`. Public constructors and methods are unchanged (#41).

## Upgrading

Nothing to do. A server whose permissions plugin denies by default still needs nothing:
the node defaults to `true`.
