# Project Index

Structural index for MCMembership. See [`README.md`](README.md) for goals, setup, and configuration details.

## Modules

- [`api/`](api): Core interfaces and data models, including the `AccountTypes` constants and the platform-free `IdentitySource` / `IdentityBindingListener` contracts. Public entry point for other plugins to interact with the membership system.
- [`common/`](common): Core business logic — `MCMembershipManager` (caching and state) and the `IMembershipDatabase` implementations (SQLite, MySQL, PostgreSQL, MongoDB).
- [`bukkit/`](bukkit): Shared Bukkit implementation reused by every platform — the abstract plugin bootstrap, the `MCIdentityBridge` that binds the MCIdentity plugin reflectively at runtime, the integration listener it feeds, the `/membership` GUI command, and the platform-agnostic scheduler abstraction. Compiled against the plain Spigot API; MCIdentity is never on the compile classpath.
- [`platforms/spigotmc/`](platforms/spigotmc): SpigotMC entry point — installs the classic Bukkit scheduler and shades the shared modules into `MCMembershipSpigotMC`.
- [`platforms/papermc/`](platforms/papermc): PaperMC entry point — installs the classic Bukkit scheduler and shades the shared modules into `MCMembershipPaperMC`.
- [`platforms/foliamc/`](platforms/foliamc): Folia entry point — installs the region-aware async scheduler and shades the shared modules into `MCMembershipFoliaMC`.
- [`platforms/engine/`](platforms/engine): Universal "central loader" and the **only distributed artifact**. Detects the server (SpigotMC, PaperMC, or Folia) at enable time via reflection, installs the matching scheduler, and shades the shared modules together with all three platform entry points into a single `MCMembership` jar.

## Build

- `build.gradle`, `settings.gradle`, `gradle.properties`: Gradle multi-module build configuration and project identity/version. Publishing is centralized in the root `build.gradle`; only `api`, `common`, and `bukkit` publish to GitHub Packages. The platform modules build thin shaded jars that the `platforms/engine` module bundles into the single universal `MCMembership` jar that is distributed.
- `gradle/libs.versions.toml`: Centralized dependency version catalog.

## Documentation

- [`wiki/requirements.md`](wiki/requirements.md): Functional and non functional requirements.
- [`wiki/api.md`](wiki/api.md): Developer API usage — integrating another plugin with MCMembership.
- [`wiki/environment.md`](wiki/environment.md): Build and publish environment variables and infrastructure examples.
- [`wiki/system.md`](wiki/system.md): System architecture and runtime behavior.
