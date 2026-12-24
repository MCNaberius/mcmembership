# Overview

MCMembership is a multi-module Minecraft plugin that manages account-based memberships
across the Bukkit family of servers — **SpigotMC**, **PaperMC**, and **Folia** — from a
single shared codebase. Every membership binds to the **player account**, keyed by the
player UUID. [MCIdentity](https://github.com/MCOriax/mcidentity) keeps one character per
player wearing one profession at a time, so the profession worn never moves memberships and
MCMembership does not read it.

One universal jar is distributed, so there is no per-platform download to choose between. It
needs the [MCLibs](https://github.com/MCEngine/plugin-libs) plugin.

* **Platform:** [github.com](https://github.com)
* **Organization:** [MCNaberius](https://github.com/MCNaberius)
* **Repository:** [mcmembership](https://github.com/MCNaberius/mcmembership)
* **License:** MCNaberius Open Core License (MIT with one added condition), see [`LICENSE`](../../LICENSE)

## Features

- **Multi-platform from one implementation.** SpigotMC, PaperMC, and Folia share the same
  logic; only the scheduler differs, and MCLibs picks it.
- **Player accounts.** Memberships are keyed to the player UUID (account type `player`),
  loaded on join and evicted on quit.
- **Open account types.** The account type is free-form, so another plugin can bind
  memberships to its own entities — a clan plugin under the type `clan` keyed by the clan
  UUID, a guild plugin under `guild`, and so on. See [`api.md`](api.md).
- **Membership management.** Granting, revoking, and querying active memberships, with
  optional expiration dates; expired memberships are archived rather than deleted.
- **Membership GUI.** `/membership` opens a paged view of every membership of the viewer's
  own player account, one custom head per type, sized to the memberships on the page. Guarded by `mcnaberius.mcmembership.command.use`,
  which every player has by default.
  See [`configuration.md`](configuration.md).
- **Memberships as titles.** A membership type can equally be a title — `zombie_slayer`,
  `champion` — earned from an achievement, a quest, or a ranking, so no separate title
  plugin is needed.
- **Efficient caching.** A `ConcurrentHashMap` based cache with periodic eviction of
  expired entries keeps database load low.
- **Five storage backends.** SQLite (default, local file), MySQL, PostgreSQL, MongoDB, and the
  central server.

## Technical details

- **Language:** Java 25
- **Build system:** Gradle (Groovy DSL), multi-module
- **Target platforms:** SpigotMC, PaperMC, and Folia on the `26.3` or `26.4` API line
- **Required plugin:** MCLibs 0.5.0 or newer
- **Optional dependency:** MCAgents, declared `softdepend`, for the read-only AI tools

How the modules fit together is described in [`architecture.md`](architecture.md); what the
plugin requires to build and run is in [`requirements.md`](requirements.md).
