# Configuration

MCMembership is configured through `config.yml` in the `plugins/MCMembership` folder. The
file shipped inside the universal jar is the default; the values below are those defaults.
Build and publish variables are separate and live in
[`../environments/env.md`](../environments/env.md).

## Commands

| Command | Description |
| --- | --- |
| `/membership` | Opens a paged GUI showing every active membership of **your membership account** — your player account. Requires `mcnaberius.mcmembership.command.use`, which every player has by default. One account can hold several membership types at once (for example `vip` and `mvp`), and each renders as a custom head. The window grows one row for every nine memberships and fills any leftover slots with a black glass pane. |
| `/membership version check` | Checks for a newer version, see [Version check](#version-check). |

## Permissions

Every node is declared in `plugin.yml` with a default, so it can be granted or revoked with
any permissions plugin. `/membership` only ever reads the sender's own memberships, and
MCMembership has no command that grants, revokes, or reads another account's memberships —
that is done through the API ([`api.md`](api.md)) — so there is no admin node.

| Node | Default | Grants |
| --- | --- | --- |
| `mcnaberius.mcmembership.command.use` | `true` | `/membership` — open the GUI of your own membership account. Revoke it to hide the GUI from a group. |
| `mcnaberius.mcmembership.command.version` | `op` | `/membership version check`. |
| `mcnaberius.mcmembership.*` | `op` | Every node above. |

## Version check

`/membership version check` compares the running version with the newest `v{version}` tag of
[MCNaberius/mcmembership](https://github.com/MCNaberius/mcmembership) and tells you the result. The plugin does the same
once after every server start, and writes the result to the server log. A `/reload` does not
repeat it. The command needs `mcnaberius.mcmembership.command.version`, which operators have by default.

## config.yml

```yaml
# Head textures for the /membership GUI, keyed by membership type. Any type
# without an entry here (including titles such as zombie_slayer or champion)
# falls back to the "default" texture.
types:
  default: <base64 head texture>
  vip: <base64 head texture>
  mvp: <base64 head texture>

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

# Cache maintenance
cache:
  # How often (in minutes) unused answers are removed from memory.
  prune_interval_minutes: 5

# The OpenRouter API key and the model per modality this plugin's agent work
# runs on. 'global' uses MCAgents' own value for the same key.
agents:
  token: global
  text: global
  image: global
  video: global
  speech: global
  decisions: global
  embeddings: global
  rerank: global
  transcription: global
  audio: global
```

The nine modality keys (`text`, `image`, `video`, `speech`, `decisions`, `embeddings`,
`rerank`, `transcription`, `audio`) ship as `global`. Each is read on its own:
`global` resolves the same key from MCAgents (7.0.0 or newer), and any other value is an
OpenRouter model id.

## Notes on the values

* **`database.type`** selects the backend at enable time. An unsupported value is fatal:
  the plugin logs `Unsupported database type: …` and shuts down rather than starting
  without storage. SQLite needs no external service; the other three connect with the
  credentials given in their own section.
* **`types`** maps a membership type to a base64 head texture for the GUI. Any type without
  an entry falls back to `default`, so titles need no configuration to render.
* **`cache.prune_interval_minutes`** controls how often unused answers are removed from
  memory. An answer is used for at most 60 seconds, and a join reads again, so a change made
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
  account type. The binding is logged once at enable time, and there is no `config.yml` key
  that overrides it.

## The `agents` block

The OpenRouter API key (`token`) and the model per modality MCMembership's AI agent work runs on.

| Value | Meaning |
| --- | --- |
| `global` (the default) | Use what MCAgents is configured with: the same key under `agents` in `plugins/MCAgents/config.yml`, so the whole server shares one key and one model per modality. |
| anything else | Used as written: an OpenRouter model id such as `openrouter/free` for a modality (lower-cased), or an OpenRouter API key for `token`. |

* **How `global` is resolved.** At runtime, on every read, from the running MCAgents, so the
  answer follows MCAgents enabling, disabling or reloading. Without MCAgents a `global` value
  resolves blank; an explicit value is still used as written.
* **Where it is read.** `MCMembershipLifecycle` reads the block on enable, and
  `MCMembershipProvider` exposes `getAgentsSettings()`, `getAgentsModel()` and `getAgentsToken()`. MCMembership sends no AI
  prompts of its own today — its [AI tools](ai-tools.md) are answered on whatever model the
  calling player uses — so the block is what later agent work reads. The startup log names
  the model (`global (MCAgents)` or the value), never the key. Restart after changing it.

Running an external database for MySQL, PostgreSQL, or MongoDB is covered in
[`../environments/env.md`](../environments/env.md).
