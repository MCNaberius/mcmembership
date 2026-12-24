# Setup

How to build MCMembership from source and install it on a server. Environment variables and
optional database services are documented in [`env.md`](env.md).

## Prerequisites

* **Java 25** or newer.
* A **SpigotMC**, **PaperMC**, or **Folia** server on the `26.3` or `26.4` API line.
* The [**MCLibs**](https://github.com/MCEngine/plugin-libs) plugin, 0.5.0 or newer.
* The **MCAgents** plugin, 7.0.0 or newer, optionally. It is declared as `softdepend: [MCAgents, MCMultiverse, MCRealm]`. Installing it registers
  the read-only membership AI tools — see [`../information/ai-tools.md`](../information/ai-tools.md).

The bundled Gradle wrapper provisions its own JDK 25 toolchain, so no system Gradle is
needed and the local JDK does not have to match.

## Build

```bash
./gradlew build
```

Set `GITHUB_ACTOR` and `GITHUB_TOKEN` first, as described in [`env.md`](env.md).

Useful variants:

```bash
./gradlew test                          # tests only
./gradlew :platforms:engine:shadowJar   # just the distributed jar
./gradlew clean build                   # full rebuild
```

## The artifact

The single universal plugin jar is produced at
`platforms/engine/build/libs/MCMembership-<version>.jar`. It runs on SpigotMC, PaperMC, and Folia.

## Install

1. Copy `MCMembership-<version>.jar` and the MCLibs jar into the server's `plugins/` folder.
2. Start the server once. The plugin creates `plugins/MCMembership/config.yml` with the
   defaults, using SQLite and requiring no external database.
3. Adjust `config.yml` if another backend or custom head textures are wanted
   ([`../information/configuration.md`](../information/configuration.md)), then restart.

## Publish the libraries

Only the `api`, `common`, and `bukkit` modules are published, to GitHub Packages:

```bash
./gradlew publish
```

This needs a `GITHUB_TOKEN` with the `write:packages` scope, as described in
[`env.md`](env.md).

## Development container

`.devcontainer/` provides a Java 25 and Gradle environment with the Java, Gradle, GitHub,
and YAML extensions preconfigured, for editors that support dev containers.
