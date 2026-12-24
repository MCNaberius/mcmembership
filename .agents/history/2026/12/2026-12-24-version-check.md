---
name: Plugin Class and Version Check
description: Only start and stop left in the plugin class, and a version check from the repository tags.
tags:
  - agents/history
date: 2026-12-24
---

# Plugin Class and Version Check

## Plugin Class

- `MCMembershipPlugin` holds only the calls of the server. `MCMembershipLifecycle` starts and stops the parts, as the plugin class did before.
- `getAgentsSettings`, `getAgentsModel` and `getAgentsToken` moved from `MCMembershipPlugin` to `MCMembershipProvider`, on `AgentAccess` of MCLibs. A plugin that called them on the plugin class changes the class.
- Compiles against MCLibs 0.5.0, which a server now needs.

## Version Check

- `/membership version check`, node `mcnaberius.mcmembership.command.version` (op), and one check after every server start. Both come from `PluginVersions.enable` of MCLibs, called once the command is registered.
- The running version is `version` of `plugin.yml`, which Gradle fills from `project-version`. The repository is `website` of `plugin.yml`. No Java file names a version.
