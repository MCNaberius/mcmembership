---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the repository.
tags:
  - agents/state
updated: 2026-12-22
---

# Known Issues

- A database read that is under way while its account is invalidated can put the old list back into the cache, until the next invalidation or the prune of an expired entry. Evidence: `MCMembershipProvider#getAccountMemberships`.
- `updated_at` on MySQL and PostgreSQL is written in the database session's time zone and read in the server's, so `updatedAt` is wrong when the two differ. Evidence: `CURRENT_TIMESTAMP` in both `upsertSql()` methods and the table definitions in `AbstractJdbcMembershipDatabase`.
- SQLite keeps `ended_time` in the server's local time, so moving the database to a server in another time zone shifts every expiry. Changing it needs a migration of stored rows. Evidence: `MCMembershipSQLite#writeEndedTime`.
- The `agents` settings are read and exposed through `MCMembershipPlugin`, but MCMembership itself sends no prompt with them. Evidence: `getAgentsModel()` and `getAgentsToken()` have no caller in this repository.
