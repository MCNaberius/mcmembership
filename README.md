# MCMembership

MCMembership is a robust, multi-module Minecraft plugin designed to manage account-based memberships across the entire Bukkit family of servers — **SpigotMC**, **PaperMC**, and **Folia** — from a single shared codebase. It integrates with [MCIdentity](https://github.com/MCOriax/mcidentity) so that every membership is bound to a player's active **identity**, not to the raw player account.

## Project Structure

This project follows a modular architecture to ensure separation of concerns and platform independence:

- **`api/`**: Defines the core interfaces and data models. It serves as the primary entry point for other plugins or extensions to interact with the membership system.
- **`common/`**: Contains the core business logic, including the `MCMembershipManager` for caching and state management, and the `IMembershipDatabase` implementations (SQLite, MySQL, PostgreSQL, MongoDB).
- **`bukkit/`**: The shared Bukkit implementation reused by every platform — the abstract plugin bootstrap, the MCIdentity integration listener, and a platform-agnostic scheduler abstraction. It is compiled against the plain Spigot API so a single module can back all three platforms.
- **`platforms/spigotmc/`**, **`platforms/papermc/`**, **`platforms/foliamc/`**: Thin platform entry points. Each installs the scheduler appropriate for its platform and shades the shared modules into one plugin jar (`MCMembershipSpigotMC`, `MCMembershipPaperMC`, `MCMembershipFoliaMC`).

## Features

- **Multi-Platform**: One shared implementation targets SpigotMC, PaperMC, and Folia with no duplicated logic; each platform produces its own plugin artifact.
- **MCIdentity Integration**: Memberships are keyed to the active identity UUID (account type `identity`, `AccountTypes.IDENTITY` in the `api` module), loaded when an identity is equipped and evicted when it is unequipped.
- **Open Account Types**: The account type is free-form, so other plugins can bind memberships to their own entities — a clan plugin can use the type `clan` keyed by the clan UUID, a guild plugin the type `guild` keyed by the guild UUID, and so on. Each clan and each guild then has its own memberships, exactly like each identity does. See [Developer API Usage](wiki/api.md).
- **Membership Management**: Support for granting, revoking, and querying active memberships with expiration dates.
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

The plugin jar for each platform is produced under `platforms/<platform>/build/libs/`.

### Configuration

The plugin can be configured via `config.yml` in the `plugins/MCMembership` folder:

```yaml
# Enable or disable the plugin
enable: true

# License type (default: free)
license: "free"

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

---
Developed by [jetsadawijit](https://github.com/jetsadawijit)
