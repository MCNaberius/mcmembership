# Configuration

MCMembership is configured through `config.yml` in the `plugins/MCMembership` folder. The
file shipped inside the universal jar is the default; the values below are those defaults.
Build and publish variables are separate and live in
[`../environments/env.md`](../environments/env.md).

## Commands

| Command | Description |
| --- | --- |
| `/membership` | Opens a paged GUI showing every active membership of **your membership account** — your active identity where MCIdentity is installed, your player account where it is not. Requires `mcnaberius.mcmembership.command.use`, which every player has by default. One account can hold several membership types at once (for example `vip` and `mvp`), and each renders as a custom head. The window grows one row for every nine memberships and fills any leftover slots with a black glass pane. |

## Permissions

Every node is declared in `plugin.yml` with a default, so it can be granted or revoked with
any permissions plugin. `/membership` only ever reads the sender's own memberships, and
MCMembership has no command that grants, revokes, or reads another account's memberships —
that is done through the API ([`api.md`](api.md)) — so there is no admin node.

| Node | Default | Grants |
| --- | --- | --- |
| `mcnaberius.mcmembership.command.use` | `true` | `/membership` — open the GUI of your own membership account. Revoke it to hide the GUI from a group. |
| `mcnaberius.mcmembership.*` | `op` | Every node above. |

## config.yml

```yaml
# Enable or disable the plugin
enable: true

# License type (default: free)
license: "free"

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

# Central server (MCEngine/server-expressjs), used when database.type is "central".
# The same block, with the same shape, in every plugin on the network.
central_server:
  url: "https://api.server.com"   # base URL, no trailing slash
  token: ""                       # the central server's SERVER_API_TOKEN
  timeout_seconds: 120            # HTTP request timeout

# Cache maintenance
cache:
  # How often (in minutes) expired memberships are evicted from the in-memory cache.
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
`global` resolves the same key from MCAgents (6.3.0 or later; an older MCAgents
resolves only the text model), and any other value is an OpenRouter model id. An
`agents.model` left over from an older `config.yml` is read as the text model.

## Notes on the values

* **`database.type`** selects the backend at enable time. An unsupported value is fatal:
  the plugin logs `Unsupported database type: …` and shuts down rather than starting
  without storage. SQLite needs no external service; the other three connect with the
  credentials given in their own section.
* **`types`** maps a membership type to a base64 head texture for the GUI. Any type without
  an entry falls back to `default`, so titles need no configuration to render.
* **`cache.prune_interval_minutes`** controls how often expired memberships are dropped from
  the in-memory cache. Expiry itself is stored per membership; pruning only affects the
  cache.
* The JDBC and MongoDB drivers are declared as server `libraries` in the plugin descriptor
  and downloaded by the server, so no driver has to be installed by hand.
* **The account binding is not configured — it is detected.** MCIdentity is declared
  `softdepend: [MCIdentity, MCAgents]`, so installing or removing that plugin is what switches
  memberships between the `identity` and `player` account types. The choice is logged once
  at enable time, and there is no `config.yml` key that overrides it.

## `agents.model` / `agents.token`

The model and OpenRouter API key MCMembership's AI agent work runs on.

| Value | Meaning |
| --- | --- |
| `global` (the default) | Use what MCAgents is configured with: its own `agents.model` and `agents.token` in `plugins/MCAgents/config.yml`, so the whole server shares one model and key. |
| anything else | Used as written: an OpenRouter model id such as `openrouter/free` for `model` (lower-cased), or an OpenRouter API key for `token`. |

* **How `global` is resolved.** At runtime, on every read, through the public
  `getAgentsModel()` and `getAgentsToken()` getters MCAgents 6.2.0 added to its plugin
  class. MCMembership calls them by reflection — MCAgents is never on its build — so the
  answer follows MCAgents enabling, disabling or reloading.
* **Fallback.** Against an MCAgents older than 6.2.0 the same values are read from its
  provider's `getDefaultModel()` and `getServerApiKey()`. Without MCAgents, a `global` value
  resolves blank; an explicit value is still used as written.
* **Where it is read.** `AbstractMCMembershipPlugin` reads the block on enable and exposes
  `getAgentsSettings()`, `getAgentsModel()` and `getAgentsToken()`. MCMembership sends no AI
  prompts of its own today — its [AI tools](ai-tools.md) are answered on whatever model the
  calling player uses — so the block is what later agent work reads. The startup log names
  the model (`global (MCAgents)` or the value), never the key. Restart after changing it.

Running an external database for MySQL, PostgreSQL, or MongoDB is covered in
[`../environments/env.md`](../environments/env.md).
