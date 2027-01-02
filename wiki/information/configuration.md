# Configuration

MCMembership has no `config.yml`. MCLibs keeps the settings of every plugin in one database, and all servers that
share this database have the same settings. Without any setup, MCMembership runs on the defaults below.

There are two ways to change a setting:

* **Ask the AI:** `/membership chat` or `/membership ask <text>`, such as "keep the memberships in MySQL". This needs MCAgents and
  MCAgentsChat, and the node `mcnaberius.mcmembership.command.settings`, which operators have. The AI never gets a password, token or key:
  you type it in the chat when you are asked, and it goes straight into the database, encrypted.
* **By command:** `/mclibs settings set MCMembership <setting> <value>`, in the game or in the console, for operators. `/mclibs settings get
  MCMembership` shows every setting. A password, token or key is set with `/mclibs settings secret MCMembership <setting>`: you type it
  after the command, when you are asked. This needs MCLibs 0.20.0 or newer, which ignores a `config.yml` in the folder of a plugin.

A change counts after a restart. [Settings of every plugin](https://github.com/MCEngine/mclibs/blob/master/wiki/guides/settings.md)
explains how servers share settings, the key file, and settings of one server only.

When MCLibs uses a shared database that MCMembership supports, MCMembership keeps its data there too. Set `database.type` only when MCMembership should use
another one.

Build and publish variables are separate and live in
[`../environments/env.md`](../environments/env.md).

## Commands

| Command | Description |
| --- | --- |
| `/membership` | Opens a paged GUI showing every active membership of **your membership account** — your player account. Requires `mcnaberius.mcmembership.command.use`, which every player has by default. One account can hold several membership types at once (for example `vip` and `mvp`), and each renders as a custom head. The window grows one row for every nine memberships and fills any leftover slots with a black glass pane. |
| `/membership titles` | Lists every title. Everyone may. |
| `/membership history` | Shows how often and when you got each title. |
| `/membership help` | Lists the commands you may use. |
| `/membership version check` | Checks for a newer version, see [Version check](#version-check). |

## Titles

A membership is one **title** an account holds, such as `vip` or `zombie_slayer`. A title has a name (`a-z`, `0-9`,
`_`, at most 50), a display name that players read, and a head texture. No title exists until you make one, and only an
existing title can be given. Where a title is asked for, `zombie_slayer` and `Zombie Slayer` are the same. Renaming a title keeps its holders. The commands below are for operators; each has its own
node, `mcnaberius.mcmembership.command.` plus the word in the last column. The console can use them too.

| Command | What it does | Node ending |
| --- | --- | --- |
| `/membership title create <name> [display name]` | Makes a title. | `title.create` |
| `/membership title rename <title> <new name>` | Renames it. | `title.rename` |
| `/membership title display <title> <display name>` | Changes what players read. | `title.display` |
| `/membership title texture <title> <base64\|default>` | Changes the head. | `title.texture` |
| `/membership title delete <title>` | Deletes a title nobody holds. Revoke it from its holders first. | `title.delete` |
| `/membership title holders <title>` | Lists who holds it, at most 50. | `title.holders` |
| `/membership list <player>` | Lists the titles of a player. | `list` |
| `/membership received <player> [title]` | Shows how often and when a player got titles. | `received` |
| `/membership title history <title>` | Shows who got a title, how often and when. | `title.history` |
| `/membership grant <player> <title> [duration]` | Gives a title. A duration is such as `30d`, `12h`, `1d12h` or `permanent`, which is also the default. Giving a held one sets the new end. | `grant` |
| `/membership revoke <player> <title>` | Takes it away. | `revoke` |

`<player>` is the name or UUID of a player who has been on the server. The AI has a tool for each of these, see
[AI tools](ai-tools.md).

### History

Each time a title is given is kept for ever: when, by whom, until when, when it ended, and whether it expired, was
revoked or was replaced. Giving a title again counts again, also while the player holds it. The history starts with
version 5.2.0, stays when the title is deleted, and follows a renamed title. An answer shows the 20 highest counts and the 20 latest times.

## Ask the AI

| Command | Permission | What it does |
| --- | --- | --- |
| `/membership ask <text>` | `mcnaberius.mcmembership.command.ask` | Asks the AI one question or gives it one task. |
| `/membership chat [text]` | `mcnaberius.mcmembership.command.chat` | Starts a conversation. Write in the chat, and type `exit` to end it. |

These need MCAgents and MCAgentsChat. The AI gets only the tools of this plugin that you may use yourself, so an answer
costs few tokens. It asks before it changes something, as your `/agents mode` says. Wait for an answer before you send
the next message. Everyone has both permissions.
Changing settings also needs `mcnaberius.mcmembership.command.settings`, which operators have.

## Chat alerts

MCMembership tells players in the chat what happened to them. Each alert is a setting that you can turn off, with
`/mclibs settings set MCMembership alerts.<name> false` or by asking the AI. It counts at once.

| Setting | The player is told |
| --- | --- |
| `alerts.title_received` | They got a title, or it got another end. |
| `alerts.title_ended` | A title was taken away or has ended. |

Only a player who is online is told. A title that ends is noticed within a few minutes, see `cache.prune_interval_minutes`.

## Event and audit log

MCMembership writes what happens to the log of MCLibs. `/membership log events` shows it, and `/membership log audit` shows who changed what.
Both need `mcnaberius.mcmembership.command.log`, which operators have. Whoever has it can also ask the AI, with `/membership ask`.

| Entry | Log | What it says |
| --- | --- | --- |
| `membership.given` | audit | A membership was given or its end changed: the membership, its display name, when it ends and who gave it. |
| `membership.revoked` | audit | A membership was taken away. |
| `membership.expired` | audit | A membership ended. |
| `title.created`, `title.deleted` | audit | A title was made or deleted. |
| `title.renamed` | audit | A title got another name, with the old one. |
| `title.updated` | audit | The display name or the texture of a title changed. |

Every use of a command, every menu a player opens, every use of an AI tool, each changed setting, failed and slow
database calls, warnings, the start and the stop are written too. The log never holds chat, passwords, tokens, keys,
addresses, coordinates or items. [The log of every plugin](https://github.com/MCEngine/mclibs/blob/master/wiki/guides/logs.md)
explains the filters and how long entries are kept.

## Permissions

Every node is declared in `plugin.yml` with a default, so it can be granted or revoked with
any permissions plugin. Players have `command.use`, `command.titles` and `command.history`; every command that names another player or
changes a title is for operators. The nodes of the title commands are in [Titles](#titles), those of the AI tools in
[AI tools](ai-tools.md).

| Node | Default | Grants |
| --- | --- | --- |
| `mcnaberius.mcmembership.command.use` | `true` | `/membership` — open the GUI of your own membership account. Revoke it to hide the GUI from a group. |
| `mcnaberius.mcmembership.command.titles` | `true` | `/membership titles`. |
| `mcnaberius.mcmembership.command.version` | `op` | `/membership version check`. |
| `mcnaberius.mcmembership.*` | `op` | Every node above, and the title commands. |

## Version check

`/membership version check` compares the running version with the newest `v{version}` tag of
[MCNaberius/mcmembership](https://github.com/MCNaberius/mcmembership) and tells you the result. The plugin does the same
once after every server start, and writes the result to the server log. A `/reload` does not
repeat it. The command needs `mcnaberius.mcmembership.command.version`, which operators have by default.

## Settings and their defaults

```yaml
# Titles are not settings. Each is made with /membership title create or the create_title
# tool, and keeps its own name and head texture in the database.

# The head texture (base64) of a title that has none, in the /membership GUI.
default_texture: <base64 head texture>

# Database configuration
database:
  # Type of database: sqlite, mysql, postgresql, mongodb, central
  type: "sqlite"

  # Configuration for SQLite
  sqlite:
    file: "mcmembership.db"

  # Configuration for MySQL
  mysql:
    host: "localhost"
    port: 3306
    database: "mcmembership"
    username: "root"
    password: ""
    ssl: false

  # Configuration for PostgreSQL
  postgresql:
    host: "localhost"
    port: 5432
    database: "mcmembership"
    username: "postgres"
    password: ""
    ssl: false

  # Configuration for MongoDB
  mongodb:
    connection_string: "mongodb://localhost:27017"
    database: "mcmembership"

# Central server (MCEngine/server-axum), used when database.type is "central".
# The same block, with the same shape, in every plugin on the network.
central_server:
  url: "https://api.server.com"   # base URL, no trailing slash; https, except for this machine
  token: ""                       # an issued key of the central server, or its master key
  timeout_seconds: 120            # HTTP request timeout

# What players are told in the chat, see Chat alerts.
alerts:
  title_received: true
  title_ended: true

# Cache maintenance
cache:
  # How often (in minutes) unused answers are removed from memory.
  prune_interval_minutes: 5
```

## Notes on the values

* **`database.type`** selects the backend at enable time. An unsupported value is fatal:
  the plugin logs `Unsupported database type: …` and shuts down rather than starting
  without storage. SQLite needs no external service; the other three connect with the
  credentials given in their own section.
* **`default_texture`** is the head of a title without a texture of its own.
* **`cache.prune_interval_minutes`** controls how often unused answers are removed from
  memory and ended memberships are taken away. An answer is used for at most 60 seconds, and a join reads again, so a change made
  on another server shows after a minute at the latest. An expired membership is never
  reported as active.
* **`ssl`** of `mysql` and `postgresql`: `false` encrypts the connection when the database
  server can, `true` also refuses a server without a valid certificate for the host.
* **`central_server.token`** takes an issued key of the central server (`mcc_...`). This is
  recommended: one key per game server, scoped to what its plugins need. It signs each
  request and is never sent itself. The master key (`MCCENTRAL_SERVER_API_KEY`) works too.
* **`central_server.url`** must start with `https://`, except for a server on this machine.
  The plugin refuses to start with any other address.
* End times are stored in UTC, so servers in different time zones agree. An end time that
  cannot be read is an error, never a permanent membership.
* The JDBC and MongoDB drivers come with MCLibs, and the server downloads them, so no driver
  has to be installed by hand.
* **The account binding is not configured.** Memberships always belong to the `player`
  account type. The binding is logged once at enable time, and there is no setting
  that overrides it.

## AI key and models

The AI key and the model for each of the nine kinds of AI work are settings of MCLibs, set once for every
plugin, such as `/mclibs settings set MCLibs agents.text <model>`. A value left at `global`, the default, means
what MCAgents uses. `MCMembershipProvider` exposes `getAgentsSettings()`, `getAgentsModel()` and
`getAgentsToken()`. MCMembership sends no AI prompts of its own today. A change counts after a restart.

Running an external database for MySQL, PostgreSQL, or MongoDB is covered in
[`../environments/env.md`](../environments/env.md).
