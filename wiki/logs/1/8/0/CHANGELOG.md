# Changelog — 1.8.0

**Released:** 2026-11-12

A minor release. Every MCMembership AI tool names a permission node, so MCAgents 6.9.0 and
later only offer a player the tools they may use and no tokens go on the rest.

## Added

- `PluginTool#getPermission()`, answered to MCAgents through the tool adapter (#47).
- `mcnaberius.mcmembership.tool.get_my_memberships` (`default: true`) for `get_my_memberships` (#47).
- `mcnaberius.mcmembership.tool.check_my_membership` (`default: true`) for `check_my_membership` (#47).

## Upgrading

Drop in the new jar. Players keep the tools they have today; deny a node to hide one.
Older MCAgents versions ignore the nodes.
