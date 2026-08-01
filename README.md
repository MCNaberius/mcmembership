# MCMembership

MCMembership is a robust, multi-module Minecraft plugin designed to manage account-based memberships across the entire Bukkit family of servers — **SpigotMC**, **PaperMC**, and **Folia** — from a single shared codebase. It integrates with [MCIdentity](https://github.com/MCOriax/mcidentity) so that every membership is bound to a player's active **identity**, not to the raw player account.

## Project Overview

* **Platform:** [github.com](https://github.com)
* **Organization:** [MCNaberius](https://github.com/MCNaberius)
* **Repository:** [mcmembership](https://github.com/MCNaberius/mcmembership)

## Project Structure

This project follows a modular architecture to ensure separation of concerns and platform independence:

- **`api/`**: Defines the core interfaces and data models. It serves as the primary entry point for other plugins or extensions to interact with the membership system.
- **`common/`**: Contains the core business logic, including the `MCMembershipManager` for caching and state management, and the `IMembershipDatabase` implementations (SQLite, MySQL, PostgreSQL, MongoDB).
- **`bukkit/`**: The shared Bukkit implementation reused by every platform — the abstract plugin bootstrap, the MCIdentity integration (bound reflectively at runtime, never compiled against), and a platform-agnostic scheduler abstraction. It is compiled against the plain Spigot API so a single module can back all three platforms.
- **`platforms/spigotmc/`**, **`platforms/papermc/`**, **`platforms/foliamc/`**: Thin platform entry points. Each installs the scheduler appropriate for its platform (`MCMembershipSpigotMC`, `MCMembershipPaperMC`, `MCMembershipFoliaMC`). They compile the shared modules `compileOnly`, so their jars carry only their own entry point and are bundled by the engine rather than distributed.
- **`platforms/engine/`**: The universal "central loader" — the single distributed jar. It detects the server (SpigotMC, PaperMC, or Folia) at enable time, installs the matching scheduler, and shades the shared modules and all three platform entry points into one `MCMembership` jar.

## Features

- **Multi-Platform**: One shared implementation targets SpigotMC, PaperMC, and Folia with no duplicated logic, packaged as a single universal jar that detects the server at enable time and installs the matching scheduler.
- **MCIdentity Integration**: Memberships are keyed to the active identity UUID (account type `identity`, `AccountTypes.IDENTITY` in the `api` module), loaded when an identity is equipped and evicted when it is unequipped.
- **Open Account Types**: The account type is free-form, so other plugins can bind memberships to their own entities — a clan plugin can use the type `clan` keyed by the clan UUID, a guild plugin the type `guild` keyed by the guild UUID, and so on. Each clan and each guild then has its own memberships, exactly like each identity does. See [Developer API Usage](wiki/api.md).
- **Membership Management**: Support for granting, revoking, and querying active memberships with expiration dates.
- **Membership GUI**: The `/membership` command (no permission required) opens a paged GUI showing every membership of the player's active identity, one custom head per membership type. The window sizes itself to the memberships on the page, growing one row for every nine memberships and padding the leftover slots with a black glass pane, so a handful of memberships open a compact single row view instead of a fixed six row window.
- **Memberships as Titles**: Memberships can also be used as titles, e.g. `zombie_slayer` or `champion`. A title might be gained through an achievement, a quest, a top-ranker reward, or a top-up. There is no need to create a separate title plugin, since the membership system adapts to this use case — grant the title as a membership type and it appears in the GUI like any other membership.
- **Efficient Caching**: Uses a `ConcurrentHashMap` based cache with periodic eviction of expired entries to reduce database load.
- **Database Support**: Persistent storage support for:
  - **SQLite** (Default, local file)
  - **MySQL** (Remote server)
  - **PostgreSQL** (Remote server)
  - **MongoDB** (NoSQL support)

## Technical Details

- **Language**: Java 25
- **Build System**: Gradle (Groovy DSL)
- **Target Platforms**: SpigotMC, PaperMC, and Folia (26.1.x API line)

## Getting Started

### Prerequisites

- Java 25 or higher
- A SpigotMC, PaperMC, or Folia server
- The [MCIdentity](https://github.com/MCOriax/mcidentity) plugin installed on the server (a required dependency)

### Building

```bash
./gradlew build
```

No credentials are required to build: the server platform APIs and MCIdentity are all reached by runtime reflection rather than compiled against.

The single universal plugin jar is produced under `platforms/engine/build/libs/`. It runs on SpigotMC, PaperMC, and Folia, detecting the server automatically at enable time.

### Commands

| Command | Description |
| --- | --- |
| `/membership` | Opens a paged GUI showing every active membership of your **active identity**. No permission is required. One identity can hold several membership types at once (e.g. `vip` and `mvp`), and each renders as a custom head. The window grows one row for every nine memberships and fills any leftover slots with a black glass pane. |

### Configuration

The plugin can be configured via `config.yml` in the `plugins/MCMembership` folder:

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
  # Type of database: sqlite, mysql, postgresql, mongodb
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

# Cache maintenance
cache:
  # How often (in minutes) expired memberships are evicted from the in-memory cache.
  prune_interval_minutes: 5
```

## Developers

MCMembership provides an API for developers to integrate with the membership system. You can access the `MCMembershipProvider` through the main plugin instance. See [Developer API Usage](wiki/api.md) for details.

## Requirements

- **Java 25** or newer (the Gradle build provisions its own JDK 25 toolchain).
- A **SpigotMC**, **PaperMC**, or **Folia** server (build `26.1.x` API line).
- The **MCIdentity** plugin, installed on the server as a hard dependency.
- This repository is a plugin extension for those servers — it is not a standalone application.
- No external database is required by default (SQLite). MySQL, PostgreSQL, or MongoDB are needed only when configured as the backend.

## Documentation

Detailed documentation lives in the [`wiki/`](wiki/) directory:

- [`wiki/requirements.md`](wiki/requirements.md) — functional and non functional requirements.
- [`wiki/api.md`](wiki/api.md) — developer API usage for integrating another plugin.
- [`wiki/environment.md`](wiki/environment.md) — build and publish environment variables and infrastructure examples.
- [`wiki/system.md`](wiki/system.md) — system architecture and runtime behavior.

---
Developed by [jetsadawijit](https://github.com/jetsadawijit)
