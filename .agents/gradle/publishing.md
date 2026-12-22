---
name: Publishing
description: Which mcmembership modules publish to GitHub Packages, which jar is distributed, and what goes into the jar.
tags:
  - agents/domain
  - area/gradle
related:
  - "[[module-boundaries]]"
  - "[[gradle-build]]"
  - "[[release-workflows]]"
source-paths:
  - build.gradle
  - platforms/engine/
updated: 2026-12-22
---

# Publishing

Three libraries publish to GitHub Packages and one universal jar is distributed.

Two distinct outputs: **three libraries** published to GitHub Packages for other plugins to
compile against, and **one plugin jar** distributed to server operators.

## The published libraries

`api`, `common` and `bukkit`, and only these three. The publication,
repository, POM metadata and credentials come from the `io.github.mcengine.build-logic`
convention plugin applied in the root `build.gradle`.

* Repository: `https://maven.pkg.github.com/${git-org-name}/${git-repository}`, both read
  from `gradle.properties` (`MCNaberius/mcmembership`).
* Coordinates: `io.github.mcnaberius:mcmembership-{module}`, version `project-version`.
* Command: `./gradlew publish`.
* Credentials: `GITHUB_ACTOR` and `GITHUB_TOKEN` with `write:packages`, from the
  environment, documented in `wiki/environments/env.md`.

Never publish `platforms/engine` or `tools`. They are shaded into the plugin jar, not
libraries; publishing one would ship a second copy of shared classes to consumers.

## The distributed artifact

The universal `MCMembership` jar from `platforms/engine` is the only artifact operators
install. The convention plugin shades every module into it once. A resource that must ship
goes into `platforms/engine/src/main/resources/`.

The JDBC and Mongo drivers are not shaded; `plugin.yml` lists them under `libraries:` so
the server downloads them.

## Releases

A release is recorded under `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md` and described in
[[release-workflows|Release Workflows]].
