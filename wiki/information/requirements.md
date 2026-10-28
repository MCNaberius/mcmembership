# Requirements

This document lists the functional and non functional requirements of MCMembership.
It is a plugin extension for the Bukkit family of Minecraft servers, not a standalone
application.

## Runtime requirements

- **Java 25** or newer on the server that runs the plugin.
- A **SpigotMC**, **PaperMC**, or **Folia** server on the `26.3.x` API line. Deploy the single
  universal `MCMembership` jar; it detects the server at enable time, so there is no
  per-platform jar to choose.
- The **MCIdentity** plugin (`MCOriax/mcidentity`) is **optional**. It is declared as
  `softdepend: [MCIdentity, MCAgents]` in every platform `plugin.yml`, so it initializes first when it
  is installed, and the plugin loads normally when it is not. Installing it is what binds
  memberships to identities rather than to player accounts.
- The **MCAgents** plugin (`MCPaimon/mcagents`) is **optional** too, on the same `softdepend`
  line. When it is installed the read-only membership AI tools register with it; when it is
  not, nothing else changes.
- A database backend. **SQLite** is the default and needs no external service. **MySQL**,
  **PostgreSQL**, or **MongoDB** are required only when selected as the backend.

## Build requirements

- The bundled **Gradle wrapper**. No system Gradle is required.
- A **Java 25** toolchain. The Gradle build provisions its own JDK 25 toolchain.
- **No credentials to build.** MCIdentity is bound reflectively at runtime, so no MCIdentity
  artifact is resolved at compile time. **GitHub Packages credentials** are needed only to
  publish the `api`, `common`, and `bukkit` libraries. See
  [`env.md`](../environments/env.md) for the variables involved.

## Functional requirements

- **Membership lifecycle.** Grant, revoke, and query active memberships, each with an optional
  expiration date. A membership without an expiration never expires.
- **Account binding.** Every membership is keyed to an account, and which account depends on
  what is installed. With MCIdentity, the account is the active identity UUID under account
  type `identity` (`AccountTypes.IDENTITY`), loading on equip and evicting on unequip. Without
  it, the account is the player UUID under account type `player` (`AccountTypes.PLAYER`),
  loading on join and evicting on quit. The binding is chosen once at enable time and logged,
  so a server never holds accounts under both types.
- **Open account types.** The account type is free form, so other plugins can bind memberships
  to their own entities, for example a clan plugin keyed by the clan UUID or a guild plugin
  keyed by the guild UUID. Each entity keeps its own memberships.
- **Titles.** A membership type can double as a title (for example `zombie_slayer` or
  `champion`). No separate title plugin is needed; a granted title appears in the GUI like any
  other membership.
- **Membership GUI.** The `/membership` command opens a paged GUI of the sender's own account,
  one custom head per membership type, guarded by `mcnaberius.mcmembership.command.use`
  (default `true`, so every player has it until an operator revokes it). The inventory sizes itself
  to the memberships on the page (one row for every nine memberships) and pads leftover slots,
  and the navigation row when a second page exists, with a black glass pane. A custom head
  texture is chosen per membership type, falling back to a `default` texture.

## Non functional requirements

- **Multi platform.** One shared implementation targets SpigotMC, PaperMC, and Folia with no
  duplicated logic, distributed as a single universal jar. The platform modules build thin
  jars that the `engine` bundles; only the engine jar is released.
- **Thread safety.** Inventory access always runs on the thread that owns the player (the main
  thread on Spigot and Paper, the region thread on Folia) through the scheduler abstraction.
- **Performance.** A `ConcurrentHashMap` based cache with periodic eviction of expired entries
  keeps database load low.
- **Extensibility.** The published `api`, `common`, and `bukkit` libraries expose the
  `MCMembershipProvider` so third party plugins can integrate. See [`api.md`](api.md).
