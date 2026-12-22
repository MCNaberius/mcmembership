# Changelog — 3.0.0

**Released:** 2026-12-22

A smaller MCMembership. The code it shared with other MCEngine family plugins now comes from
the MCLibs plugin, and three storage and expiry bugs are fixed. This is a major version
because MCLibs is required and the published libraries lose classes.

## Changed

- MCMembership needs the MCLibs plugin, 0.1.0 or newer.
- MCAgents stays optional. The AI tools and `global` agent settings need MCAgents 7.0.0 or newer.
- SQLite, MySQL and PostgreSQL refuse an account whose UUID is not a UUID, or whose type is
  not lower snake_case of at most 50 characters. Before, only PostgreSQL checked the UUID.
- A `central_server.url` that is not an HTTP address stops the plugin at startup instead of
  failing every request.
- An unreachable database, MongoDB included, stops the plugin at startup. MongoDB can take
  about 30 seconds to give up.
- For plugin developers: the plugin class on every server is
  `io.github.mcnaberius.bukkit.MCMembershipPlugin`, and a storage backend creates its tables
  only when `initialize()` is called, not in its constructor.
- The build uses `io.github.mcengine.build-logic` 0.3.0 from the Gradle Plugin Portal.

## Removed

- The `license` setting, which was only logged.
- The `agents.model` key of old `config.yml` files is no longer read. Use `agents.text`.
- Library classes: `MCMembershipManager` and `getManager()` (use `MCMembershipProvider`),
  `hasActiveMembership` (use `getAccountMemberships`), `AbstractMCMembershipPlugin` (use
  `MCMembershipPlugin`), and `AccountTypes`, `AgentsSettings`, `SharedAccounts`, `Schedulers`
  and `SkullTextures` (use the MCLibs classes).
- The `exportJar` task and `ENGINE_PLUGIN_JAR_PATH`. Download the jar from the GitHub
  release, or take it from `platforms/engine/build/libs/` after a build.

## Fixed

- An expired membership was still reported as active until the next cache cleanup.
- On MySQL, creating the tables failed on every start after the first, because the index
  already existed.
- A failure while creating the tables was ignored. It is now logged, and the plugin stops.
- On SQLite, `updatedAt` was off by the server's UTC offset.

## Security

- The central server token is only ever sent to the configured server, never to the target
  of a redirect.

## Upgrading

1. Install MCLibs 0.1.0 or newer. If you use the AI tools, install MCAgents 7.0.0 or newer.
2. If `config.yml` still has `agents.model`, move its value to `agents.text`. Delete the
   `license` line.
3. Replace the MCMembership jar and restart. Tables, commands and permission nodes are
   unchanged.
4. Plugins built against MCMembership: use the 3.0.0 libraries and the replacements above.
