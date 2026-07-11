# Project Index

Structural index for MCMembership. See [`README.md`](README.md) for goals, setup, and configuration details.

## Modules

- [`api/`](api): Core interfaces and data models. Public entry point for other plugins to interact with the membership system.
- [`common/`](common): Core business logic — `MCMembershipManager` (caching and state) and the `IMembershipDatabase` implementations (SQLite, MySQL, PostgreSQL, MongoDB).
- [`platforms/papermc/`](platforms/papermc): PaperMC (Bukkit/Spigot) implementation — plugin lifecycle, configuration, and server integration.

## Build

- `build.gradle`, `settings.gradle`, `gradle.properties`: Gradle multi-module build configuration and project identity/version.
- `gradle/libs.versions.toml`: Centralized dependency version catalog.
