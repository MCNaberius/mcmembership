# Changelog: 4.6.0

**Released:** 2026-12-28

MCMembership keeps an event log and an audit log.

## Added

- `/membership log events` shows what happened, and `/membership log audit` who changed what, with filters for the player, the type, the severity, the time and the server. Both need `mcnaberius.mcmembership.command.log`, which operators have. Whoever has it can also ask the AI, with `/membership ask`.
- Entries of MCMembership itself:
  - `membership.given`: A membership was given or its end changed: the membership and when it ends.
  - `membership.revoked`: A membership was taken away.
- Every use of a command, every menu, every use of an AI tool, each changed setting, failed and slow database calls, warnings, the start and the stop are recorded too.

The log never holds chat, passwords, tokens, keys, addresses, coordinates or items.

## Upgrading

Stop the server, update MCLibs to 0.14.0 or newer, replace the jar and start the server. Permissions you set stay as they are. With `database.type: central` in MCLibs, the central server needs 1.8.0 or newer.
