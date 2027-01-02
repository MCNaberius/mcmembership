# Overview

MCMembership is a multi-module Minecraft plugin that manages account-based memberships
across the Bukkit family of servers — **SpigotMC**, **PaperMC**, and **Folia** — from a
single shared codebase. Every membership binds to the **player account**, keyed by the
player UUID. [MCIdentity](https://github.com/MCOriax/mcidentity) keeps one character per
player wearing one profession at a time, so the profession worn never moves memberships and
MCMembership does not read it.

One universal jar is distributed, so there is no per-platform download to choose between. It
needs the [MCLibs](https://github.com/MCEngine/mclibs) plugin.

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
  optional expiration dates; each time a title is given is kept, with when it ended and why.
- **Membership GUI.** `/membership` opens a paged view of every membership of the viewer's
  own player account, one custom head per title, sized to the memberships on the page. Guarded by `mcnaberius.mcmembership.command.use`,
  which every player has by default.
  See [`configuration.md`](configuration.md).
- **Titles.** A membership is a title an account holds, `vip` as much as `zombie_slayer`. Titles are made and renamed
  in game or by the AI, and another plugin can give one as a reward.
- **Chat alerts.** A player reads in the chat when they got a title and when one was taken away or ended. Each can
  be turned off.
- **Efficient caching.** Memberships are kept in memory for up to 60 seconds, which keeps database
  load low.
- **Five storage backends.** SQLite (default, local file), MySQL, PostgreSQL, MongoDB, and the
  central server.

## Technical details

- **Language:** Java 25
- **Build system:** Gradle (Groovy DSL), multi-module
- **Target platforms:** SpigotMC, PaperMC, and Folia on the `26.3` or `26.4` API line
- **Required plugin:** MCLibs 0.20.0 or newer
- **Optional dependency:** MCAgents, declared `softdepend`, for the AI tools

How the modules fit together is described in [`architecture.md`](architecture.md); what the
plugin requires to build and run is in [`requirements.md`](requirements.md).
