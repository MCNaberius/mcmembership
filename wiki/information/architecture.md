# System Architecture

MCMembership is a modular, multi platform Bukkit plugin. One shared implementation backs
SpigotMC, PaperMC, and Folia. Each platform provides a thin entry point, and the `engine` module
bundles all of them plus the shared modules into a single universal jar — the only distributed
artifact — that detects the running server at enable time and installs the matching scheduler.

## Modules

| Module | Gradle path | Published | Responsibility |
| --- | --- | --- | --- |
| `api` | `:api` | Yes (`io.github.mcnaberius:api`) | Core interfaces and immutable data models, including the `AccountTypes` constants and the `MembershipAccountSource` contract that names which account a player's memberships belong to. The integration surface for other plugins. |
| `common` | `:common` | Yes (`io.github.mcnaberius:common`) | Business logic: the `MCMembershipManager` cache and state, and the `IMembershipDatabase` backends (SQLite, MySQL, PostgreSQL, MongoDB, and the central server). |
| `tools` | `:tools` | No | Read-only MCAgents AI tools (`get_my_memberships`, `check_my_membership`), pure Java. Implements a local mirror of the MCAgents `AITool` contract and reaches MCAgents only through a reflective proxy. Shaded by the engine. See [AI tools](ai-tools.md). |
| `bukkit` | `:bukkit` | Yes (`io.github.mcnaberius:bukkit`) | Shared Bukkit layer: the abstract plugin bootstrap, the player cache listener, the `/membership` command and GUI, and the scheduler abstraction. Compiled against the plain Spigot API. |
| `platforms/spigotmc` | `:platforms:spigotmc` | No | SpigotMC entry point; installs the classic Bukkit scheduler. Built as a thin jar (`MCMembershipSpigotMC`) bundled by the engine. |
| `platforms/papermc` | `:platforms:papermc` | No | PaperMC entry point; installs the classic Bukkit scheduler. Built as a thin jar (`MCMembershipPaperMC`) bundled by the engine. |
| `platforms/foliamc` | `:platforms:foliamc` | No | Folia entry point; installs the region aware scheduler. Built as a thin jar bundled by the engine. |
| `platforms/engine` | `:platforms:engine` | No | Universal "central loader" and the only distributed artifact. Detects the server at enable time, installs the matching scheduler, and shades the shared modules and all three platform entry points into one `MCMembership` jar. |

Dependency direction: `api` ← `common` ← `bukkit` ← { `spigotmc`, `papermc`, `foliamc` } ← `engine`, with `tools`
depending on `api` alone and used by `bukkit` (`compileOnly`) and the `engine` (`implementation`).
Modules reference each other with Gradle `project(':...')` references, so one build compiles the
whole project with no intermediate publishing step. The platform modules now compile the shared
modules `compileOnly`, so their jars are thin; the `engine` shades `api`/`common`/`bukkit` exactly
once and bundles the three thin platform jars.

## Platform abstraction

The `bukkit` module compiles against the plain Spigot API, the common denominator across all
three platforms, and hides scheduling differences behind a scheduler abstraction. Spigot and
Paper install the classic Bukkit scheduler; Folia installs a region aware scheduler. Inventory
and player operations are always dispatched to the thread that owns the player, so the same GUI
and listener code is safe on every platform.

## Platform detection

The engine picks its scheduler from marker classes probed with `Class.forName`, ordered from the
most specific server to the least, because each flavour is a superset of the next:

| Flavour | Markers | Scheduler |
| --- | --- | --- |
| Folia | `io.papermc.paper.threadedregions.RegionizedServer` | Region aware async scheduler |
| Paper | `com.destroystokyo.paper.event.server.AsyncTabCompleteEvent`, `io.papermc.paper.configuration.GlobalConfiguration`, `com.destroystokyo.paper.PaperConfig` | Classic Bukkit scheduler |
| Spigot | none — the fallback when nothing more specific matches | Classic Bukkit scheduler |

A flavour matches when *any* of its markers resolves, so detection survives a server moving or
removing one: Paper dropped `com.destroystokyo.paper.PaperConfig` in 1.19, which is why the
Paper API event class is the primary marker and the configuration classes are secondary. The
engine compiles against the Folia API alone — the superset of all three — so no Spigot or Paper
artifact is on its classpath.

## The account binding

A membership is keyed by an account type plus an account UUID. `MembershipAccountSource` in the
`api` module answers which pair a player maps onto, and MCMembership ships one binding:

| Account type | Account UUID | Cache warmed / evicted on |
| --- | --- | --- |
| `player` (`AccountTypes.PLAYER`) | The player UUID | Player join / quit |

`AbstractMCMembershipPlugin.bindAccountSource()` (through `MembershipAccountBinder`) binds it
**once, at enable time**, registers `MCMembershipPlayerListener` over Bukkit's join and quit
events, and logs the binding. Everything downstream, the `/membership` command included, reads
the account type off the source it was handed. Nothing enumerates account types, so a
third-party consumer supplying its own source travels the same path as the binding shipped here.

MCIdentity is not read. It keeps one character per player UUID, wearing one profession at a
time, so a profession change never moves memberships and leaves nothing in the cache to clear.

## MCAgents integration

MCAgents is optional: `softdepend: [MCAgents, MCMultiverse, MCRealm]` loads it first when
it is installed. On enable, `MCAgentsToolRegistrar` in `bukkit/agents/` finds the `MCAgents`
plugin, calls its `getProvider()` reflectively, loads
`io.github.mcpaimon.mcagents.tools.AITool` from that plugin's classloader, and calls
`registerTool(AITool)` with a proxy built by `MCAgentsToolAdapter` for each tool in the `tools`
module. It also adds a `membership` tool category through `registerCategory` where the provider
has it. No MCAgents artifact is on the build. An absent MCAgents logs one info line; one that
cannot be bound logs one warning, and the plugin carries on without the tools. The tools read
through `BukkitMembershipToolPort`, which uses the same account source and provider as
`/membership`.

The `agents` block of `config.yml` (`config/AgentsSettings`) names the model and OpenRouter key
this plugin's agent work runs on. Its `global` values are read from MCAgents on every call by
`MCAgentsGlobal` in `bukkit/agents/`, which calls the `getAgentsModel()` / `getAgentsToken()`
getters MCAgents 6.2.0 added to its plugin class, or the provider's `getDefaultModel()` /
`getServerApiKey()` on an older MCAgents. Without MCAgents both resolve blank. The plugin
exposes the result as `getAgentsModel()` and `getAgentsToken()` — see
[Configuration](configuration.md).

## Caching and persistence

`MCMembershipManager` holds membership state in a `ConcurrentHashMap` based cache and prunes
expired entries on a periodic schedule (`cache.prune_interval_minutes`) to keep database load
low. Persistence goes through the `IMembershipDatabase` abstraction, with interchangeable
SQLite, MySQL, PostgreSQL, MongoDB and central-server backends selected by `database.type` in
`config.yml`. The three SQL backends share one base,
`AbstractJdbcMembershipDatabase` in `io.github.mcnaberius.common.database.jdbc`, which runs the
reads, the archive transaction and the table definitions; each dialect keeps its own upsert. The central backend (`io.github.mcnaberius.mcmembership.common.central`) keeps
every membership on [`MCEngine/server-expressjs`](https://github.com/MCEngine/server-expressjs)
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

The `accounts` statement of each dialect is
`common/src/main/resources/schema/accounts/{dialect}.sql`, byte-identical to the copy in
every plugin that shares the table, and `SharedAccountsTest` pins its SHA-256. Whichever
plugin starts first creates it; `plugin.yml` soft depends on MCMultiverse and MCRealm so
that, when installed, they start first. `SharedAccounts.ensure` inserts the account if it
is missing, in the same connection, before every membership write. SQLite connections turn
`PRAGMA foreign_keys` on, and the PostgreSQL URL sets `stringtype=unspecified` so an account
UUID string fills a `UUID` column; on PostgreSQL an account UUID must therefore be a real
UUID. MongoDB registers accounts the same way in an `accounts` collection with the same four
fields and a unique index over the pair. The central backend leaves accounts to the server.
MCMembership never creates `account_property`, which belongs to MCMultiverse and MCRealm.

## Membership GUI

The `/membership` command builds a paged inventory of the sender's own account, one custom head
per membership type. It is guarded by `mcnaberius.mcmembership.command.use` (default `true`),
named once in `commands/MembershipPermissions` and checked by the handler as well as declared
on the command in every `plugin.yml`. The
inventory height is derived from the memberships on the current page: one content row for every
nine memberships, plus a navigation row only when the memberships span more than one page.
Leftover content slots and the navigation row are padded with a black glass pane whose tooltip
is hidden, so the filler shows no hover text. Because the navigation row moves with the
inventory height, the previous and next arrow slots are stored on the inventory holder and read
back by the click listener, which cancels every interaction and repaginates on an arrow click.
