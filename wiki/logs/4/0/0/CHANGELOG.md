# Changelog — 4.0.0

**Released:** 2026-12-24

MCMembership has one API class now, and skills that show other plugins how to use it. This is
a major version because the Java packages move and the plugin class loses its getters.

## Added

- `accountType()`, `accountsReady()` and `accountUuid(UUID)` on `MCMembershipProvider`.
- `MCMembershipProvider` is registered with Bukkit's `ServicesManager`.
- Skills for plugin developers in `skills/`: check, grant and revoke a membership.

## Changed

- For plugin developers: the Java packages start with `io.github.mcnaberius.mcmembership`.
  The provider is `io.github.mcnaberius.mcmembership.common.MCMembershipProvider`.
- The command, the player listener and the AI tools use the provider.

## Removed

- `MCMembershipPlugin.getProvider()` and `getAccountSource()` (load the provider from the
  `ServicesManager`).
- `pruneExpired()` and `shutdown()` on the provider, and its constructor that takes a database.

## Upgrading

1. Replace the MCMembership jar and restart. Commands, permissions, `config.yml`, tables and
   stored data are unchanged.
2. Plugins built against MCMembership: use the 4.0.0 libraries, change the imports, and load
   the provider with `Bukkit.getServicesManager().load(MCMembershipProvider.class)`. The
   `bukkit` library is no longer needed.
