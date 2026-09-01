---
name: publishing
description: Which modules publish to GitHub Packages, which artifact is distributed, and the credentials each needs.
---

# Publishing

Two distinct outputs, and they must not be confused: **three libraries** published to
GitHub Packages for other plugins to compile against, and **one plugin jar** distributed to
server operators.

## The published libraries

`api`, `common`, and `bukkit` — and only these three. The root `build.gradle` applies
`maven-publish` to them by name and returns early for every other module; each declares its
own `mavenJava` publication with a name and description, while the shared POM metadata
(project URL, developer) stays centralized in the root.

* Repository: `https://maven.pkg.github.com/${git-org-name}/${git-repository}`, both read
  from `gradle.properties`.
* Coordinates: group `io.github.mcnaberius`, version `project-version`.
* Command: `./gradlew publish`.
* Credentials: `GITHUB_ACTOR` and `GITHUB_TOKEN` with the `write:packages` scope, from the
  environment. They are never committed and never hard-coded —
  [`../../wiki/environments/env.md`](../../wiki/environments/env.md).

**Never add a platform module to the publish list.** They are shaded plugin artifacts, not
libraries; publishing one would ship a second copy of every shared class to consumers.

## The distributed artifact

The universal `MCMembership` jar from `platforms/engine` is the **only** artifact server
operators install. The three platform jars are thin, exist to be bundled, and are not
distributed on their own.

What the engine's `shadowJar` guarantees, and what a change to it must preserve:

* Each shared module is shaded **exactly once** — which is why `bukkit` and the platform
  modules take the shared modules `compileOnly`
  ([`module-boundaries.md`](module-boundaries.md)).
* Exactly one `plugin.yml` and one `config.yml` survive: the engine's own copies. Every
  duplicate arriving from a bundled platform jar is excluded, so the jar has a single
  authoritative descriptor and default config.
* `mergeServiceFiles()` stays on — the JDBC and Mongo drivers depend on service metadata
  surviving the shade.
* Gradle Module Metadata generation stays disabled, so Maven clients resolve the shadow jar
  rather than a metadata variant that points at unbundled dependencies.

Adding a resource that must ship in the jar means adding it to the engine's own resources
and confirming it is not filtered out by the duplicate exclusion.

## Versions

`project-version` in `gradle.properties` feeds the libraries, the jar, and the expanded
`plugin.yml`. Never bump it on your own initiative — `{shared}/rules/versioning.md`. A
release is recorded under `wiki/logs/{Major}/{Minor}/{Patch}/` per
`{shared}/creators/changelog-creator.md`.
