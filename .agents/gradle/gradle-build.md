---
name: Gradle Build and Test
description: Build configuration, wrapper commands, build credentials, existing tests and pre-commit checks for mcmembership.
tags:
  - agents/domain
  - area/gradle
related:
  - "[[publishing]]"
  - "[[release-workflows]]"
source-paths:
  - build.gradle
  - settings.gradle
  - common/build.gradle
  - tools/build.gradle
updated: 2026-12-24
---

# Gradle Build and Test

The Gradle commands, credentials and tests that verify a change.

## Commands

| Purpose | Command |
|---|---|
| Full build, tests included | `./gradlew build` |
| Tests only | `./gradlew test` |
| One module | `./gradlew :common:test`, `./gradlew :bukkit:build` |
| The distributed jar | `./gradlew :bukkit:shadowJar` |
| Publish the three libraries | `./gradlew publish` (see [[publishing|Publishing]]) |
| Clean rebuild | `./gradlew clean build` |

The jar is `build/libs/MCMembership-{version}.jar`.

Always use the bundled wrapper, never a system `gradle`. The build provisions its own JDK
25 toolchain through the foojay resolver, so no local JDK needs to match.

## Configuration

`build.gradle` applies `io.github.mcengine.build-logic` 0.5.1 from the Gradle Plugin Portal
and sets `mcengineBuild.pluginName` and, for the MCLibs libraries, `packageRepositories`. The plugin supplies group and version, the toolchain,
UTF-8, the repositories, the server APIs, JUnit, the `plugin.yml` expansion, the jar names,
publishing and the shaded server jar. A module's build file
holds only the dependencies it adds.

## Credentials

`GITHUB_ACTOR` and `GITHUB_TOKEN` (`read:packages`) must be in the environment: the MCLibs
libraries come from the GitHub Packages of `MCEngine/mclibs`. `./gradlew publish` needs
`write:packages`.

## The tests that exist

* `api`: `MembershipAccountSourceTest`.
* `common`: `MCMembershipProviderTest` (the provider stays an API file), `MembershipCacheTest` (expiry and invalidation),
  `MCMembershipCentralTest` (the central backend against a local HTTP stub),
  `MCMembershipSQLiteSharedAccountsTest` (the shared `accounts` table and the history).
* `tools`: `MembershipToolsTest`, `ToolPermissionTest`.
* `bukkit`: `MembershipCacheListenerTest`, `CommandVisibilityTest`, `HelpVisibilityTest`,
  `PluginDescriptorTest` (main class, dependencies and permission nodes of
  `plugin.yml`).

## Before a commit

1. `./gradlew build` passes, compilation and tests.
2. A build-script change stays configuration-cache safe; the cache is on in
   `gradle.properties`, so an unsafe change fails the build for everyone.
