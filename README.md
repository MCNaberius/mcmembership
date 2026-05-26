# MCMembership

MCMembership is a robust, multi-module Minecraft plugin designed to manage account-based memberships (e.g., for players or guilds) across different platforms, starting with PaperMC.

## Project Structure

This project follows a modular architecture to ensure separation of concerns and platform independence:

- **`api/`**: Defines the core interfaces and data models. It serves as the primary entry point for other plugins or extensions to interact with the membership system.
- **`common/`**: Contains the core business logic, including the `MCMembershipManager` for caching and state management, and the default `IMembershipDatabase` implementation using SQLite.
- **`platforms/papermc/`**: The implementation layer for the PaperMC (Bukkit/Spigot) platform, handling plugin lifecycle, configuration, and integration with the server.

## Features

- **Multi-Platform Ready**: Core logic is decoupled from platform-specific APIs.
- **Membership Management**: Support for granting, revoking, and querying active memberships with expiration dates.
- **Efficient Caching**: Uses a `ConcurrentHashMap` based cache to reduce database load.
- **SQLite Support**: Built-in persistent storage using SQLite.
- **Extension Support**: Integrates with `MCExtensionManager` for dynamic loading of additional features.

## Technical Details

- **Language**: Java 25
- **Build System**: Gradle
- **Target Platform**: PaperMC (26.1.2+)

## Getting Started

### Prerequisites

- Java 25 or higher
- A PaperMC server

### Configuration

The plugin can be configured via `config.yml` in the `plugins/MCMembership` folder:

```yaml
# Enable or disable the plugin
enable: true

# License type (default: free)
license: "free"

# Database configuration
database:
  # Type of database (currently only 'sqlite' is supported)
  type: "sqlite"
  sqlite:
    # The filename for the SQLite database
    file: "mcmembership.db"
```

## Developers

MCMembership provides an API for developers to integrate with the membership system. You can access the `MCMembershipProvider` through the main plugin instance.

---
Developed by [jetsadawijit](https://github.com/jetsadawijit)
