---
name: SQLite Folder
description: MCMembership creates the folder of its SQLite file, so it starts on a new server.
tags:
  - agents/history
date: 2026-12-26
---

# SQLite Folder

- On a new server MCMembership stopped at the start: SQLite creates `mcmembership.db` but not `plugins/MCMembership/`. That folder was missing since the plugins write no `config.yml` any more.
- `MCMembershipSQLite` creates the folder of the file before it opens it. No other storage creates a folder.

## Verification

- `./gradlew build` passes, 41 tests. `MCMembershipSQLiteSharedAccountsTest` opens a file in a folder that does not exist and fails without the fix. Not run on a live server.
