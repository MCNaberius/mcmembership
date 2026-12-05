---
name: Publishing
description: Which mcmembership modules publish to GitHub Packages, which jar is distributed, and what the engine shading must preserve.
tags:
  - agents/domain
  - area/gradle
related:
  - "[[module-boundaries]]"
  - "[[gradle-build]]"
  - "[[release-workflows]]"
source-paths:
  - api/build.gradle
  - common/build.gradle
  - bukkit/build.gradle
  - platforms/engine/build.gradle
updated: 2026-12-05
---

# Publishing

Three libraries publish to GitHub Packages and one universal jar is distributed.

Two distinct outputs: **three libraries** published to GitHub Packages for other plugins to
compile against, and **one plugin jar** distributed to server operators.

## The published libraries

`api`, `common` and `bukkit`, and only these three. Each declares its own `mavenJava`
publication with a name and description; repository, POM metadata and credentials come
from the `io.github.mcengine.build-logic` convention plugin applied in the root
`build.gradle`.

* Repository: `https://maven.pkg.github.com/${git-org-name}/${git-repository}`, both read
  from `gradle.properties` (`MCNaberius/mcmembership`).
* Coordinates: group `io.github.mcnaberius`, version `project-version`.
* Command: `./gradlew publish`.
* Credentials: `GITHUB_ACTOR` and `GITHUB_TOKEN` with `write:packages`, from the
  environment, documented in `wiki/environments/env.md`.

Never publish a platform module or `tools`. They are shaded into the plugin jar, not
libraries; publishing one would ship a second copy of shared classes to consumers.

## The distributed artifact

The universal `MCMembership` jar from `platforms/engine` is the only artifact operators
install. The three platform jars are thin and exist to be bundled.

What the engine's `shadowJar` guarantees, and what a change to it must preserve:

* Each shared module is shaded exactly once, which is why the other modules take shared
  modules `compileOnly` ([[module-boundaries|Module Boundaries]]).
* Exactly one `plugin.yml` and one `config.yml` survive: the engine's own copies. A
  resource that must ship goes into `platforms/engine/src/main/resources/`.
* `mergeServiceFiles()` stays on, because the JDBC and Mongo drivers depend on service
  metadata surviving the shade.
* Gradle Module Metadata stays disabled, so Maven clients resolve the shadow jar.

The JDBC and Mongo drivers are not shaded; `plugin.yml` lists them under `libraries:` so
the server downloads them.

## Releases

A release is recorded under `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md` and described in
[[release-workflows|Release Workflows]].
