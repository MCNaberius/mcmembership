# Changelog: 4.2.0

**Released:** 2026-12-24

MCMembership can tell you when a newer version exists.

## Added

- `/membership version check` tells you whether a newer version of MCMembership exists. It needs
  `mcnaberius.mcmembership.command.version`, which operators have by default.
- MCMembership makes the same check once after every server start and writes the result to the
  server log.

## Changed

- Needs MCLibs 0.5.0 or newer.
- For developers: `getAgentsSettings`, `getAgentsModel` and `getAgentsToken` moved from
  `MCMembershipPlugin` to `MCMembershipProvider`, which the services manager gives.

## Upgrading

Update MCLibs to 0.5.0 or newer together with MCMembership, then restart. Data and existing
commands and permissions did not change. `config.yml` did not change.
