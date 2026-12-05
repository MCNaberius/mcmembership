---
name: Gradle Build and Test
description: Wrapper commands, build credentials, build outputs, existing tests and pre-commit checks for mcmembership.
tags:
  - agents/domain
  - area/gradle
related:
  - "[[publishing]]"
  - "[[reflection-integration]]"
  - "[[release-workflows]]"
source-paths:
  - build.gradle
  - settings.gradle
  - platforms/engine/build.gradle
updated: 2026-12-05
---

# Gradle Build and Test

The Gradle commands, credentials and tests that verify a change.

## Commands

| Purpose | Command |
|---|---|
| Full build, tests included | `./gradlew build` |
| Tests only | `./gradlew test` |
| One module | `./gradlew :common:test`, `./gradlew :platforms:engine:build` |
| The distributed jar | `./gradlew :platforms:engine:shadowJar` |
| Publish the three libraries | `./gradlew publish` (see [[publishing|Publishing]]) |
| Clean rebuild | `./gradlew clean build` |

Always use the bundled wrapper, never a system `gradle`. The build provisions its own JDK
25 toolchain through the foojay resolver, so no local JDK needs to match.

## Credentials

`settings.gradle` resolves the `io.github.mcengine.build-logic` convention plugin from
GitHub Packages (`MCEngine/gradle-plugin`), so even `./gradlew build` reads `GITHUB_ACTOR`
and `GITHUB_TOKEN` (a token with `read:packages`) from the environment. No MCIdentity or
MCAgents artifact is fetched; both stay off the classpath per
[[reflection-integration|Reflection Integration]].

## What the build produces

`platforms/engine` sets `build.dependsOn shadowJar` and `build.finalizedBy exportJar`, so a
plain `./gradlew build` also shades the universal jar and copies it to the repository root
`build/` directory, and to `ENGINE_PLUGIN_JAR_PATH` when that variable is set.

## The tests that exist

* `api`: `MembershipAccountSourceTest`.
* `common`: `MCMembershipManagerPruneTest` (cache eviction of expired memberships),
  `MCMembershipCentralTest` (the central backend against a local HTTP stub),
  `SharedAccountsTest` and `MCMembershipSQLiteSharedAccountsTest` (the shared `accounts`
  table).
* `tools`: `MembershipToolsTest`, `ToolPermissionTest`.
* `bukkit`: `MembershipTypeTexturesTest`, `AgentsSettingsTest`, `MCAgentsGlobalTest`,
  `MCAgentsToolRegistrarTest`, `MembershipCacheListenerTest`.
* Every platform module and the engine: a structure test asserting the entry point wiring
  and the `softdepend` line.

## Before a commit

1. `./gradlew build` passes, compilation and tests.
2. A change to a reflective binding, a marker class or a scheduler ships with the test that
   would have caught the break.
3. A build-script change stays configuration-cache safe; the cache is on in
   `gradle.properties`, so an unsafe change fails the build for everyone.
