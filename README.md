# MCMembership

MCMembership is a multi-module Minecraft plugin that manages account-based memberships
across the entire Bukkit family of servers — **SpigotMC**, **PaperMC**, and **Folia** —
from a single shared codebase, shipped as one universal jar. Every membership binds to the **player account**, keyed by the player UUID.

## Features

- One shared implementation for SpigotMC, PaperMC, and Folia, distributed as a single jar.
- **Player accounts.** Memberships key to the player (account type `player`) and load on
  join and evict on quit. MCIdentity is not needed: it keeps one character per player
  wearing one profession at a time, so the profession worn never moves memberships.
- Open account types, so another plugin can give its own entities memberships.
- Granting, revoking, and querying memberships, with optional expiry and archival.
- One API class, `MCMembershipProvider`, for other plugins, loaded from Bukkit's `ServicesManager`.
- `/membership` — a paged GUI of your account's memberships, one head per title, guarded by
  `mcnaberius.mcmembership.command.use` (default `true`) — see
  [Configuration](wiki/information/configuration.md#permissions).
- Optional [MCAgents AI tools](wiki/information/ai-tools.md): players ask about their own memberships, operators manage titles.
- Titles with commands to make, rename, give and take them, see [Titles](wiki/information/configuration.md#titles).
- SQLite, MySQL, PostgreSQL, and MongoDB storage backends, or `database.type: central` to keep memberships on the central server shared by the whole network.

## Ask the AI

`/membership ask <text>` asks the AI one question, and `/membership chat` starts a conversation. The AI gets only the tools of MCMembership that you
may use, so an answer costs few tokens. Operators can change settings this way too. It needs MCAgents and MCAgentsChat. See
[Ask the AI](wiki/information/configuration.md#ask-the-ai) and [the settings](wiki/information/configuration.md).

## Quick start

```bash
./gradlew build
```

Java 25 is provisioned by the Gradle toolchain. Set `GITHUB_ACTOR` and `GITHUB_TOKEN` first:
the MCLibs libraries come from GitHub Packages. The universal jar lands in
`build/libs/`; drop it into a server's `plugins/` folder next to
[MCLibs](https://github.com/MCEngine/mclibs) 0.16.0 or newer and start the server.

## Documentation

Start here:

- [`wiki/information/overview.md`](wiki/information/overview.md) — what MCMembership is and
  what it does.
- [`wiki/environments/setup.md`](wiki/environments/setup.md) — build, install, run, publish.
- [`wiki/information/api.md`](wiki/information/api.md) — integrating another plugin.

- [`wiki/information/configuration.md`](wiki/information/configuration.md) — commands,
  permissions, and the settings.

## Skills

[`skills/`](skills/) holds one skill per job for developers of other plugins: check, grant and revoke a membership and manage titles. An AI agent can follow each with that file alone.

## Working with agents

Agents working in this repository start from [`AGENTS.md`](AGENTS.md).

## License

MCMembership is open core. You may use, change and sell it under the
[MCNaberius Open Core License](LICENSE), which is the MIT License with one added condition: if
you build on it, fork it, distribute it or sell it, say where the original comes from and
link to <https://github.com/MCNaberius/mcmembership>.
[Read what this means](https://mcengine.github.io/license/).

---
Developed by [jetsadawijit](https://github.com/jetsadawijit)
