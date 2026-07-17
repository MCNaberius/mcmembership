# Project Index

Structural index for MCMembership. See [`README.md`](README.md) for goals, setup, and configuration details.

## Modules

- [`api/`](api): Core interfaces and data models, including the `AccountTypes` constants. Public entry point for other plugins to interact with the membership system.
- [`common/`](common): Core business logic — `MCMembershipManager` (caching and state) and the `IMembershipDatabase` implementations (SQLite, MySQL, PostgreSQL, MongoDB).
- [`bukkit/`](bukkit): Shared Bukkit implementation reused by every platform — the abstract plugin bootstrap, the MCIdentity integration listener, the `/membership` GUI command, and the platform-agnostic scheduler abstraction. Compiled against the plain Spigot API.
- [`platforms/spigotmc/`](platforms/spigotmc): SpigotMC entry point — installs the classic Bukkit scheduler and shades the shared modules into `MCMembershipSpigotMC`.
- [`platforms/papermc/`](platforms/papermc): PaperMC entry point — installs the classic Bukkit scheduler and shades the shared modules into `MCMembershipPaperMC`.
- [`platforms/foliamc/`](platforms/foliamc): Folia entry point — installs the region-aware async scheduler and shades the shared modules into `MCMembershipFoliaMC`.

## Build

- `build.gradle`, `settings.gradle`, `gradle.properties`: Gradle multi-module build configuration and project identity/version. Publishing is centralized in the root `build.gradle`; only `api`, `common`, and `bukkit` publish to GitHub Packages, while the platform modules produce shaded plugin jars.
- `gradle/libs.versions.toml`: Centralized dependency version catalog.

## Documentation

- [`wiki/requirements.md`](wiki/requirements.md): Functional and non functional requirements.
- [`wiki/api.md`](wiki/api.md): Developer API usage — integrating another plugin with MCMembership.
- [`wiki/environment.md`](wiki/environment.md): Build and publish environment variables and infrastructure examples.
- [`wiki/system.md`](wiki/system.md): System architecture and runtime behavior.
