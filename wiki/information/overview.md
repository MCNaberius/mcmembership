# Overview

MCMembership is a multi-module Minecraft plugin that manages account-based memberships
across the Bukkit family of servers — **SpigotMC**, **PaperMC**, and **Folia** — from a
single shared codebase. It integrates with
[MCIdentity](https://github.com/MCOriax/mcidentity) when that plugin is installed, binding
every membership to a player's active **identity** rather than to the raw player account.
MCIdentity is optional: without it, memberships bind to the **player account** instead, and
the plugin runs unchanged in every other respect.

One universal jar is distributed. It detects the server at enable time and installs the
matching scheduler, so there is no per-platform download to choose between.

* **Platform:** [github.com](https://github.com)
* **Organization:** [MCNaberius](https://github.com/MCNaberius)
* **Repository:** [mcmembership](https://github.com/MCNaberius/mcmembership)
* **License:** MIT

## Features

- **Multi-platform from one implementation.** SpigotMC, PaperMC, and Folia share the same
  logic; only the scheduler differs, and the engine picks it at enable time.
- **Optional MCIdentity integration.** Where MCIdentity is installed, memberships are keyed
  to the active identity UUID (account type `identity`), loaded when an identity is equipped
  and evicted when it is unequipped. Where it is not, they are keyed to the player UUID
  (account type `player`), loaded on join and evicted on quit. The binding is decided once,
  at enable time, so a server never holds accounts under both.
- **Open account types.** The account type is free-form, so another plugin can bind
  memberships to its own entities — a clan plugin under the type `clan` keyed by the clan
  UUID, a guild plugin under `guild`, and so on. See [`api.md`](api.md).
- **Membership management.** Granting, revoking, and querying active memberships, with
  optional expiration dates; expired memberships are archived rather than deleted.
- **Membership GUI.** `/membership` opens a paged view of every membership of the viewer's
  own account — their active identity, or the player account where MCIdentity is absent —
  one custom head per type, sized to the memberships on the page. Guarded by `mcnaberius.mcmembership.command.use`,
  which every player has by default.
  See [`configuration.md`](configuration.md).
- **Memberships as titles.** A membership type can equally be a title — `zombie_slayer`,
  `champion` — earned from an achievement, a quest, or a ranking, so no separate title
  plugin is needed.
- **Efficient caching.** A `ConcurrentHashMap` based cache with periodic eviction of
  expired entries keeps database load low.
- **Four storage backends.** SQLite (default, local file), MySQL, PostgreSQL, and MongoDB.

## Technical details

- **Language:** Java 25
- **Build system:** Gradle (Groovy DSL), multi-module
- **Target platforms:** SpigotMC, PaperMC, and Folia on the `26.3.x` API line
- **Optional dependency:** MCIdentity, declared `softdepend`; without it memberships bind to
  player accounts

How the modules fit together is described in [`architecture.md`](architecture.md); what the
plugin requires to build and run is in [`requirements.md`](requirements.md).
