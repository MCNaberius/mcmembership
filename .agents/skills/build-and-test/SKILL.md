---
name: build-and-test
description: Build mcmembership, run its tests and find the plugin jar. Use after any code or build change and before a commit.
metadata:
  tags: agents/skill area/gradle
  related: "gradle-build"
  updated: "2026-12-24"
---

# Build and Test

## Steps

1. Use the bundled wrapper, never a system `gradle`. It needs `GITHUB_ACTOR` and `GITHUB_TOKEN` (`read:packages`) in the environment, because the MCLibs libraries come from GitHub Packages. The toolchain downloads Java 25 when needed.
2. Full build with tests: `./gradlew build`.
3. One module: `./gradlew :common:test`. Modules are `api`, `common`, `tools`, `bukkit`, `platforms:engine`.
4. The plugin jar is `platforms/engine/build/libs/MCMembership-{version}.jar`.
5. A build script change must stay configuration-cache safe: never use `project` inside a task action.

## Verification

- The output ends with `BUILD SUCCESSFUL`. Test reports are in `{module}/build/test-results/test/`.

## Troubleshooting

> [!failure] 401 from maven.pkg.github.com
> `GITHUB_ACTOR` or `GITHUB_TOKEN` is missing or has no `read:packages`.
