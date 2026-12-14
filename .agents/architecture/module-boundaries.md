---
name: Module Boundaries
description: The eight Gradle modules, the one-way dependency direction between them, and the compile scopes that keep the universal jar correct.
tags:
  - agents/domain
  - area/architecture
related:
  - "[[repository-map]]"
  - "[[reflection-integration]]"
  - "[[publishing]]"
source-paths:
  - settings.gradle
  - api/
  - common/
  - tools/
  - bukkit/
  - platforms/
updated: 2026-12-05
---

# Module Boundaries

Eight modules, one dependency direction. A change that crosses it is a change to the architecture.

Eight Gradle modules, registered in `settings.gradle`, one direction of dependency. The
layering is what lets one shared implementation back three server platforms, so a change
that crosses it is a change to the architecture, not a convenience.

## The direction

```
api <- common
api <- tools
api, common, tools <- bukkit <- { platforms:spigotmc, platforms:papermc, platforms:foliamc } <- platforms:engine
```

Dependencies point left only. The three platform modules are siblings and must stay
mutually unaware. `tools` depends on `api` alone.

## What each module may contain

| Module | Contains | Must not contain |
|---|---|---|
| `api` | Interfaces and immutable models: `Membership`, `AccountTypes`, `IMembershipDatabase`, `account/MembershipAccountSource`. | Any Bukkit type, any database driver, any logic. It is the surface other plugins compile against. |
| `common` | Business logic: `MCMembershipManager`, `MCMembershipProvider`, the four `IMembershipDatabase` backends and the central backend. | Any Bukkit type. It must stay runnable off a server. |
| `tools` | Pure-Java MCAgents AI tools and the reflective `AITool` adapter. | Any Bukkit type or MCAgents type at compile time. |
| `bukkit` | The shared Bukkit layer: bootstrap, `/membership` command and GUI, scheduler abstraction, MCAgents registration, config readers. | Paper-only or Folia-only API. It compiles against plain `spigot-api`. |
| `platforms/{spigotmc,papermc,foliamc}` | One entry point and the scheduler that platform needs. | Business logic. If it is not platform-specific, it belongs in `bukkit` or lower. |
| `platforms/engine` | Platform detection, scheduler installation, and the shading that produces the one distributed jar. | Logic duplicated from a module it bundles. |

## Compile scopes are part of the boundary

* Shared modules are `compileOnly project(':...')` in `bukkit`, `tools` and the three
  platform modules. Their code is provided at runtime by the engine jar, which shades each
  shared module exactly once. Switching one to `implementation` duplicates classes in the
  universal jar.
* `platforms/engine` alone declares the shared modules and the three platform entry points
  as `implementation`, because it is the module that shades them.
* `compileOnly` is not inherited by the test classpath, so every module re-declares what
  its tests need as `testImplementation`. Follow that pattern rather than widening the main
  scope.

## Server APIs are mutually exclusive

`spigot-api`, `paper-api` and `folia-api` all declare the same `org.spigotmc:spigot-api`
Gradle capability and cannot sit on one classpath. `bukkit` and `platforms/spigotmc`
compile against `spigot-api`, `platforms/papermc` against `paper-api`, and
`platforms/engine` and `platforms/foliamc` against `folia-api`. Do not add a second server
API to a module to reach one class; reach it reflectively instead, per
[[reflection-integration|Reflection Integration]].

## Adding a module

A new platform follows [Add a Platform](../skills/add-platform/SKILL.md);
a new database backend follows
[Add a Database Backend](../skills/add-database-backend/SKILL.md). A
new module is registered in `settings.gradle` and stated in
[[repository-map|Repository Map]] and
`wiki/information/architecture.md` in the
same commit.
