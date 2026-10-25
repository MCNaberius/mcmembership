# Setup

How to build MCMembership from source and install it on a server. Environment variables and
optional database services are documented in [`env.md`](env.md).

## Prerequisites

* **Java 25** or newer.
* A **SpigotMC**, **PaperMC**, or **Folia** server on the `26.3.x` API line.
* The **MCIdentity** plugin, optionally. It is declared as `softdepend: [MCIdentity, MCAgents]`, so it
  initializes first when it is installed and is simply not required when it is not.
  Installing it binds memberships to identities; without it they bind to player accounts.
* The **MCAgents** plugin, optionally, on the same `softdepend` line. Installing it registers
  the read-only membership AI tools — see [`../information/ai-tools.md`](../information/ai-tools.md).

The bundled Gradle wrapper provisions its own JDK 25 toolchain, so no system Gradle is
needed and the local JDK does not have to match.

## Build

```bash
./gradlew build
```

No credentials are required. The server platform APIs and MCIdentity are all reached by
runtime reflection rather than compiled against, so the build resolves only public
repositories.

Useful variants:

```bash
./gradlew test                          # tests only
./gradlew :platforms:engine:shadowJar   # just the distributed jar
./gradlew clean build                   # full rebuild
```

## The artifact

The single universal plugin jar is produced at
`platforms/engine/build/libs/MCMembership-<version>.jar` and copied to the repository root
`build/` directory by the build. It runs on SpigotMC, PaperMC, and Folia, detecting the
server automatically at enable time.

To have the build also drop the jar into a test server's `plugins/` folder, set
`ENGINE_PLUGIN_JAR_PATH` — see [`env.md`](env.md).

## Install

1. Copy `MCMembership-<version>.jar` into the server's `plugins/` folder.
2. Install MCIdentity into the same folder **if** memberships should belong to identities
   rather than to player accounts. This step is optional and can be done later; the plugin
   picks its binding at each start and logs which one it chose.
3. Start the server once. The plugin creates `plugins/MCMembership/config.yml` with the
   defaults, using SQLite and requiring no external database.
4. Adjust `config.yml` if another backend or custom head textures are wanted
   ([`../information/configuration.md`](../information/configuration.md)), then restart.

## Publish the libraries

Only the `api`, `common`, and `bukkit` modules are published, to GitHub Packages:

```bash
./gradlew publish
```

This is the one task that needs credentials — `GITHUB_ACTOR` and a `GITHUB_TOKEN` with the
`write:packages` scope, as described in [`env.md`](env.md).

## Development container

`.devcontainer/` provides a Java 25 and Gradle environment with the Java, Gradle, GitHub,
and YAML extensions preconfigured, for editors that support dev containers.
