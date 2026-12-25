# Changelog: 4.4.0

**Released:** 2026-12-25

Fixes from a security check of the plugin.

## Fixed

- A membership changed on another server counts here after at most 60 seconds, and at once when the player joins. Before, an old answer could stay in memory.
- An end date the plugin cannot read is an error. Before, it made the membership permanent.
- End dates are stored in UTC, so they no longer move when a server has another time zone.
- A grant or revoke that is still running when the server stops is saved first.
- On MongoDB, two grants at the same moment no longer make two memberships.

## Changed

- MySQL and PostgreSQL connections are encrypted when the database can do it. `ssl: true` also checks its certificate.
- The central server must have an `https` address, unless it runs on the same machine. An issued key (`mcc_...`) signs each request and is never sent.

## Upgrading

Needs MCLibs 0.7.0 or newer. Update MCLibs first, then replace the jar and restart.
End dates written by an older version are not converted. On MongoDB, an old index of the memberships
stops the start: drop it, or start with an empty database.
