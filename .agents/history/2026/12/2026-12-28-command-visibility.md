---
name: Command Visibility
description: Players are told only about the commands they may use.
tags:
  - agents/history
date: 2026-12-28
---

# Command Visibility

The owner reported that the plugins told players about operator commands. Bukkit prints the `usage` of `plugin.yml` to
everyone, whatever they may do, and sends a command without a `permission` to every client.

- The server no longer prints the operator commands of MCMembership to every player: the usage line of `/membership` only points to `/membership help`, which lists what the reader may use.
- `/membership help` lists the commands you may use, in the console too.

## Tests

- `CommandVisibilityTest` fails when a command has no declared node or its `usage` names subcommands.

## Verification

- `./gradlew build` passed on 2026-12-28. Not run on a live server.
