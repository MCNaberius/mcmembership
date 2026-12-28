# Changelog: 4.5.2

**Released:** 2026-12-28

Players are told only about the commands they may use.

## Fixed

- The server no longer prints the operator commands of MCMembership to every player: the usage line of `/membership` only points to `/membership help`, which lists what the reader may use.
- `/membership help` lists the commands you may use, in the console too.

## Upgrading

Stop the server, replace the jar and start it. Permissions you set stay as they are. Update MCLibs to 0.13.1 too, which answers `help` for commands that have no help of their own.
