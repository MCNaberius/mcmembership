---
name: build-and-test
description: How MCMembership is built and verified — the wrapper, the toolchain, the tests that must pass, and what to check before a commit.
---

# Build and Test

## The commands

| Purpose | Command |
|---|---|
| Full build, tests included | `./gradlew build` |
| Tests only | `./gradlew test` |
| One module | `./gradlew :common:test`, `./gradlew :platforms:engine:build` |
| The distributed jar | `./gradlew :platforms:engine:shadowJar` |
| Clean rebuild | `./gradlew clean build` |

Always the **bundled wrapper**, never a system `gradle`. The build provisions its own JDK
25 toolchain through the foojay resolver, so no local JDK needs to match.

## No credentials to build

`./gradlew build` resolves only public repositories. MCIdentity is bound reflectively at
runtime, so no MCIdentity artifact is fetched —
[`reflection-integration.md`](reflection-integration.md). `GITHUB_ACTOR` and `GITHUB_TOKEN`
are needed only to publish, per [`publishing.md`](publishing.md). If a build starts asking
for credentials, something was added to a compile classpath that should not be there.

## What the build produces

`build.dependsOn shadowJar` and `build.finalizedBy exportJar` in `platforms/engine`, so a
plain `./gradlew build` also shades the universal jar and copies it to the repository root
`build/` directory — and to `ENGINE_PLUGIN_JAR_PATH` when that variable is set. All of it
is git-ignored output; never commit a jar.

## The tests that exist

* `common` — `MCMembershipManagerPruneTest`: cache eviction of expired memberships;
  `MCMembershipCentralTest`: the central backend against a local HTTP stub.
* `bukkit` — `MembershipTypeTexturesTest` and `MCIdentityBridgeTest`: config texture
  resolution, and the reflective MCIdentity binding.
* Every platform module and the engine — a structure test asserting the entry point's
  wiring.

JUnit 5 throughout, `useJUnitPlatform()` per module, tests under `src/test/java` mirroring
the main package.

## Before you commit

1. `./gradlew build` passes — compilation **and** tests.
2. A change to a reflective binding, a marker class, or a scheduler ships with the test
   that would have caught the break.
3. A build-script change is **configuration-cache safe**: values captured at configuration
   time, no `project` reference inside a task action. The cache is on by default in
   `gradle.properties`, so an unsafe change fails the build for everyone.
4. Review the diff. Index and memory updates ride in the same commit as the change they
   describe — `{shared}/git/commit-conventions.md`.

## When the build cannot run

Say so plainly and name what you could not verify. Do not report a change as verified on
the strength of reading it — an unrun build is an unverified change, and
`{shared}/rules/work-summary.md` requires the distinction to be stated.
