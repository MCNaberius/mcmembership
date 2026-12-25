---
name: Security Audit
description: Fixes of a security audit of the cache, the database backends, the central login and the stop.
tags:
  - agents/history
date: 2026-12-25
---

# Security Audit

- The cache used an answer until quit, so a join could show old memberships. `MembershipCache` now uses an answer for 60 seconds at most, and a join always reads again. It holds the read itself, so a read overtaken by a change is not used.
- MongoDB could hold one membership twice, and a revoke removed one. The index is unique, `MongoUpsert` runs a lost upsert again, and a failed revoke can be repeated.
- An unreadable end time meant permanent. Now the read fails.
- End times depended on the time zone of the server. All backends store UTC: PostgreSQL uses `TIMESTAMPTZ`, MySQL a UTC session and calendar, SQLite UTC text.
- A grant or revoke under way was lost at a stop. The plugin waits up to 10 seconds for `MembershipChanges.finish()`.
- MySQL and PostgreSQL addresses come from `MCLibsProvider`: encrypted when possible, and with `ssl: true` the certificate is checked.
- MCLibs 0.7.0: `central_server.token` takes an issued key that signs each request, and the central address must use https.
- Tables made by an earlier version are not converted.
- Checked: `./gradlew build` passes. MySQL, PostgreSQL and MongoDB were not run.
