# System Architecture

MCMembership is a modular, multi platform Bukkit plugin. One shared implementation backs
SpigotMC, PaperMC, and Folia. Each platform provides a thin entry point, and the `engine` module
bundles all of them plus the shared modules into a single universal jar — the only distributed
artifact — that detects the running server at enable time and installs the matching scheduler.

## Modules

| Module | Gradle path | Published | Responsibility |
| --- | --- | --- | --- |
| `api` | `:api` | Yes (`io.github.mcnaberius:api`) | Core interfaces and immutable data models, including the `AccountTypes` constants. The integration surface for other plugins. |
| `common` | `:common` | Yes (`io.github.mcnaberius:common`) | Business logic: the `MCMembershipManager` cache and state, and the `IMembershipDatabase` backends (SQLite, MySQL, PostgreSQL, MongoDB). |
| `bukkit` | `:bukkit` | Yes (`io.github.mcnaberius:bukkit`) | Shared Bukkit layer: the abstract plugin bootstrap, the MCIdentity integration listener, the `/membership` command and GUI, and the scheduler abstraction. Compiled against the plain Spigot API. |
| `platforms/spigotmc` | `:platforms:spigotmc` | No | SpigotMC entry point; installs the classic Bukkit scheduler. Built as a thin jar (`MCMembershipSpigotMC`) bundled by the engine. |
| `platforms/papermc` | `:platforms:papermc` | No | PaperMC entry point; installs the classic Bukkit scheduler. Built as a thin jar (`MCMembershipPaperMC`) bundled by the engine. |
| `platforms/foliamc` | `:platforms:foliamc` | No | Folia entry point; installs the region aware scheduler. Built as a thin jar bundled by the engine. |
| `platforms/engine` | `:platforms:engine` | No | Universal "central loader" and the only distributed artifact. Detects the server at enable time, installs the matching scheduler, and shades the shared modules and all three platform entry points into one `MCMembership` jar. |

Dependency direction: `api` ← `common` ← `bukkit` ← { `spigotmc`, `papermc`, `foliamc` } ← `engine`.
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

## MCIdentity integration

MCMembership binds memberships to the active identity rather than the raw player account. When
a player equips an identity, the integration listener keys membership state to the identity
UUID with account type `identity` (`AccountTypes.IDENTITY`), loading it into the cache; when the
identity is unequipped, the state is evicted. The MCIdentity classes are consumed `compileOnly`
and provided by the server at runtime, so nothing from MCIdentity is shaded into the plugin jar.

## Caching and persistence

`MCMembershipManager` holds membership state in a `ConcurrentHashMap` based cache and prunes
expired entries on a periodic schedule (`cache.prune_interval_minutes`) to keep database load
low. Persistence goes through the `IMembershipDatabase` abstraction, with interchangeable
SQLite, MySQL, PostgreSQL, and MongoDB backends selected by `database.type` in `config.yml`.

## Membership GUI

The `/membership` command builds a paged inventory, one custom head per membership type. The
inventory height is derived from the memberships on the current page: one content row for every
nine memberships, plus a navigation row only when the memberships span more than one page.
Leftover content slots and the navigation row are padded with a black glass pane whose tooltip
is hidden, so the filler shows no hover text. Because the navigation row moves with the
inventory height, the previous and next arrow slots are stored on the inventory holder and read
back by the click listener, which cancels every interaction and repaginates on an arrow click.
