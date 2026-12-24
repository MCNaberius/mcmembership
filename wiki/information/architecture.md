# System Architecture

MCMembership is a modular, multi platform Bukkit plugin. One implementation, compiled
against the plain Spigot API, runs on SpigotMC, PaperMC, and Folia, and is distributed as a
single universal jar. Code it shares with other MCEngine family plugins, such as scheduling,
comes from the [MCLibs](https://github.com/MCEngine/plugin-libs) plugin, which must be
installed.

## Modules

| Module | Gradle path | Published | Responsibility |
| --- | --- | --- | --- |
| `api` | `:api` | Yes (`io.github.mcnaberius:mcmembership-api`) | Core interfaces and immutable data models, including the `MembershipAccountSource` contract that names which account a player's memberships belong to. The integration surface for other plugins. |
| `common` | `:common` | Yes (`io.github.mcnaberius:mcmembership-common`) | Business logic: the `MCMembershipProvider` (the whole API), the cache behind it, and the `IMembershipDatabase` backends (SQLite, MySQL, PostgreSQL, MongoDB, and the central server). |
| `tools` | `:tools` | No | Read-only MCAgents AI tools (`get_my_memberships`, `check_my_membership`), pure Java. Shaded by the engine. See [AI tools](ai-tools.md). |
| `bukkit` | `:bukkit` | Yes (`io.github.mcnaberius:mcmembership-bukkit`) | The plugin itself, the same on every server: `MCMembershipLifecycle`, which the plugin class starts, the player cache listener, and the `/membership` command and GUI. |
| `platforms/engine` | `:platforms:engine` | No | `plugin.yml`, `config.yml`, and the one `MCMembership` jar that shades every module. |

Dependency direction: `api` ← `common` ← `bukkit` ← `engine`, with `tools`
depending on `api` alone and used by `bukkit` (`compileOnly`) and the `engine` (`implementation`).
Modules reference each other with Gradle `project(':...')` references, so one build compiles the
whole project with no intermediate publishing step.

## The API

`MCMembershipProvider` in `common` is the whole API, for other plugins and for the command,
listener and AI tools of this one. It only delegates: reads go to `MembershipCache`, grants
and revokes to `MembershipChanges`, account questions to `MembershipAccountSource`. The
plugin registers it with Bukkit's `ServicesManager` on enable and unregisters it on disable.

## Scheduling

Database work runs asynchronously, and inventory and player operations are always dispatched to
the thread that owns the player, through the scheduler MCLibs creates for the running server:
the classic Bukkit scheduler on Spigot and Paper, the region aware one on Folia. The same GUI
and listener code is therefore safe on every platform. An operation for a player who has left in
the meantime is dropped.

## The account binding

A membership is keyed by an account type plus an account UUID. `MembershipAccountSource` in the
`api` module answers which pair a player maps onto, and MCMembership ships one binding:

| Account type | Account UUID | Cache warmed / evicted on |
| --- | --- | --- |
| `player` (`AccountTypes.PLAYER`) | The player UUID | Player join / quit |

`MCMembershipLifecycle` binds it **once, at enable time**, registers `MCMembershipPlayerListener` over Bukkit's join and quit
events, and logs the binding. Everything downstream, the `/membership` command included, reads
the account type from `MCMembershipProvider`. Nothing enumerates account types, so a
third-party consumer supplying its own source travels the same path as the binding shipped here.

MCIdentity is not read. It keeps one character per player UUID, wearing one profession at a
time, so a profession change never moves memberships and leaves nothing in the cache to clear.

## MCAgents integration

MCAgents is optional: `softdepend: [MCAgents, MCMultiverse, MCRealm]` loads it first when it is
installed. MCAgents 7.0.0 or newer registers itself as the MCLibs `AgentService` with the server.
On enable, MCMembership looks that service up, adds a `membership` tool category and registers
each tool in the `tools` module. No MCAgents artifact is on the build. Without the service one info
line is logged and the plugin carries on without the tools. The tools read through
`BukkitMembershipToolPort`, which uses the same provider as `/membership`.

The `agents` block of `config.yml` names the models and OpenRouter key this plugin's agent work
runs on. Its `global` values are read from the running MCAgents on every call, and resolve blank
without it. `MCMembershipProvider` exposes the result as `getAgentsModel()` and `getAgentsToken()` — see
[Configuration](configuration.md).

## Caching and persistence

`MembershipCache` holds membership state in a `ConcurrentHashMap`, and the plugin prunes
expired entries on a periodic schedule (`cache.prune_interval_minutes`) to keep database load
low. Persistence goes through the `IMembershipDatabase` abstraction, with interchangeable
SQLite, MySQL, PostgreSQL, MongoDB and central-server backends selected by `database.type` in
`config.yml`. The three SQL backends share one base,
`AbstractJdbcMembershipDatabase` in `io.github.mcnaberius.mcmembership.common.database.jdbc`, which runs the
reads, the archive transaction and the table definitions; each dialect keeps its own upsert. The central backend (`io.github.mcnaberius.mcmembership.common.central`) keeps
every membership on [`MCEngine/server-axum`](https://github.com/MCEngine/server-axum)
under `/api/mcmembership`, so every server on the network shares them without database
credentials; it reads the top-level `central_server` block every plugin on the network shares.

### Tables

| Table | Key | Account columns |
|---|---|---|
| `accounts` | `(account_type, account_uuid)` | shared with MCMultiverse, MCRealm and every other account-keyed plugin |
| `memberships` | `(account_type, account_uuid, type)` | foreign key to `accounts` |
| `archived_memberships` | none | foreign key to `accounts` |

The account columns use the shared table's types on every dialect:

| Dialect | `account_type` | `account_uuid` |
|---|---|---|
| SQLite | `TEXT` | `TEXT` |
| MySQL | `VARCHAR(50)` | `VARCHAR(36)` |
| PostgreSQL | `VARCHAR(50)` | `UUID` |

The `accounts` statement of each dialect comes from the MCLibs plugin (`SharedAccounts`), the
same one for every plugin that shares the table. Whichever plugin starts first creates it;
`plugin.yml` soft depends on MCMultiverse and MCRealm so that, when installed, they start
first. The account is inserted if it is missing, in the same connection, before every
membership write. SQLite connections turn `PRAGMA foreign_keys` on. On the SQL backends an
account UUID must be a real UUID, and an account type lower-case snake_case of at most 50
characters. MongoDB registers accounts the same way in an `accounts` collection with the same four
fields and a unique index over the pair. The central backend leaves accounts to the server.
MCMembership never creates `account_property`, which belongs to MCMultiverse and MCRealm.

## Membership GUI

The `/membership` command builds a paged inventory of the sender's own account, one custom head
per membership type. It is guarded by `mcnaberius.mcmembership.command.use` (default `true`),
named once in `commands/MembershipPermissions` and checked by the handler as well as declared
on the command in `plugin.yml`. The
inventory height is derived from the memberships on the current page: one content row for every
nine memberships, plus a navigation row only when the memberships span more than one page.
Leftover content slots and the navigation row are padded with a black glass pane whose tooltip
is hidden, so the filler shows no hover text. Because the navigation row moves with the
inventory height, the previous and next arrow slots are stored on the inventory holder and read
back by the click listener, which cancels every interaction and repaginates on an arrow click.
