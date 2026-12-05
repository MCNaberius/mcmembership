---
name: Add a Platform
description: Add or change a server platform module with its entry point, scheduler, detection marker and engine wiring.
tags:
  - agents/skill
  - area/platforms
related:
  - "[[module-boundaries]]"
  - "[[reflection-integration]]"
updated: 2026-12-05
---

# Add a Platform

Use this when a new server flavour must be supported, or when an existing platform module
changes. The boundaries this procedure respects are in
[[module-boundaries|Module Boundaries]].

## When to Use

- A new server flavour must be supported, or a platform module changes.

## Before you start

Ask whether a new module is actually needed. A flavour that runs the classic Bukkit
scheduler and needs no platform-specific type does **not** need one — it needs a detection
marker and a scheduler choice in the engine. A new module is justified only by code that
cannot compile against the existing server API.

## 1. Create the module

1. Add `include 'platforms:{name}'` to `settings.gradle`.
2. Create `platforms/{name}/build.gradle` modelled on `platforms/foliamc/build.gradle`:
   * `com.gradleup.shadow` plugin;
   * `compileOnly project(':api')`, `project(':common')`, `project(':bukkit')` — never
     `implementation`, the engine shades them;
   * `compileOnly` the server API for that flavour, and `org.xerial:sqlite-jdbc` (provided
     by the server at runtime);
   * the same modules re-declared as `testImplementation`, since `compileOnly` does not
     reach the test classpath;
   * `jar { enabled = false }`, `shadowJar { archiveClassifier.set('') }`,
     `mergeServiceFiles()`, module metadata disabled, `build.dependsOn shadowJar`;
   * `base { archivesName = "MCMembership{Name}" }`;
   * `processResources` expanding `version`, `group`, `name` into `plugin.yml`.

Check the server API's Gradle capability first: `spigot-api`, `paper-api`, and `folia-api`
are mutually exclusive on one classpath.

## 2. Write the entry point

`platforms/{name}/src/main/java/io/github/mcnaberius/{name}/MCMembershipPlugin.java`
extends `AbstractMCMembershipPlugin` and overrides `createScheduler()` — nothing else. All
lifecycle, config, database, account binding, and command wiring is inherited. Add a
`package-info.java`, and a `scheduler/` package only if the platform needs its own
`PlatformScheduler`.

**No business logic here.** If you find yourself writing any, it belongs in `bukkit` or
lower.

## 3. Add the resources

`src/main/resources/plugin.yml` and `config.yml`, mirroring an existing platform. Remember
the engine keeps only its own copies when shading, so a value that must reach production
also goes into `platforms/engine/src/main/resources/`.

## 4. Wire the engine

1. Add `implementation project(':platforms:{name}')` to `platforms/engine/build.gradle`.
2. Add the module to the `['spigotmc', 'papermc', 'foliamc']` list that makes `compileJava`
   and `shadowJar` depend on each platform's `shadowJar`.
3. Add a constant to `ServerPlatform` in `MCMembershipEnginePlugin`, **positioned by
   specificity** — most specific first, since each flavour is a superset of the next — with
   one or more marker class names. Prefer a marker from that server's API that has been
   stable across versions, and keep secondary markers alongside it rather than replacing a
   set.
4. Map the flavour to its scheduler where the engine installs one.

## 5. Verify

* `./gradlew build` passes.
* A structure test exists for the new module, mirroring
  `MCMembershipPluginStructureTest` in the other platforms.
* The universal jar still contains exactly one `plugin.yml` and one `config.yml`, and each
  shared module exactly once.

## 6. Propagate

In the same commit: update
[[repository-map|Repository Map]],
`wiki/information/architecture.md`,
and `README.md` if the supported-platform list changes. The version is not bumped as part
of this.

## Related

- [[module-boundaries|Module Boundaries]]
- [[reflection-integration|Reflection Integration]]
