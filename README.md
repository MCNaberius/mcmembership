# MCMembership

MCMembership is a multi-module Minecraft plugin that manages account-based memberships
across the entire Bukkit family of servers — **SpigotMC**, **PaperMC**, and **Folia** —
from a single shared codebase. It ships as one universal jar that detects the server at
enable time. Every membership binds to the **player account**, keyed by the player UUID.

## Features

- One shared implementation for SpigotMC, PaperMC, and Folia, distributed as a single jar.
- **Player accounts.** Memberships key to the player (account type `player`) and load on
  join and evict on quit. MCIdentity is not needed: it keeps one character per player
  wearing one profession at a time, so the profession worn never moves memberships.
- Open account types, so another plugin can give its own entities memberships.
- Granting, revoking, and querying memberships, with optional expiry and archival.
- `/membership` — a paged GUI of your account's memberships, one head per type, guarded by
  `mcnaberius.mcmembership.command.use` (default `true`) — see
  [Configuration](wiki/information/configuration.md#permissions).
- Optional read-only [MCAgents AI tools](wiki/information/ai-tools.md) so players can ask about their own memberships.
- Memberships double as titles, so no separate title plugin is needed.
- SQLite, MySQL, PostgreSQL, and MongoDB storage backends, or `database.type: central` to keep memberships on the central server shared by the whole network.

## Quick start

```bash
./gradlew build
```

Java 25 is provisioned by the Gradle toolchain and no credentials are needed to build. The
universal jar lands in `platforms/engine/build/libs/` and in the root `build/` directory;
drop it into a server's `plugins/` folder and start the server once to generate
`plugins/MCMembership/config.yml`.

## Documentation

Start here:

- [`wiki/information/overview.md`](wiki/information/overview.md) — what MCMembership is and
  what it does.
- [`wiki/environments/setup.md`](wiki/environments/setup.md) — build, install, run, publish.
- [`wiki/information/api.md`](wiki/information/api.md) — integrating another plugin.

The full documentation map is
[`.agents/index/project-wiki-index.md`](.agents/index/project-wiki-index.md).

## Working with agents

Agents working in this repository start from [`AGENTS.md`](AGENTS.md). The shared
conventions it resolves are served by the `lxagents-agents-base` MCP connector and are not
stored in this repository.

## License

MIT — see [`LICENSE`](LICENSE).

---
Developed by [jetsadawijit](https://github.com/jetsadawijit)
