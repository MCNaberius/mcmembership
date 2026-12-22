---
name: Module Boundaries
description: The five Gradle modules, the one-way dependency direction between them, and the compile scopes that keep the universal jar correct.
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
updated: 2026-12-22
---

# Module Boundaries

Five Gradle modules, registered in `settings.gradle`, one direction of dependency. The
layering is what lets one shared implementation run on three servers, so a change that
crosses it is a change to the architecture, not a convenience.

## The direction

```
api <- common
api <- tools
api, common, tools <- bukkit <- platforms:engine
```

Dependencies point left only. `tools` depends on `api` alone.

## What each module may contain

| Module | Contains | Must not contain |
|---|---|---|
| `api` | Interfaces and immutable models: `Membership`, `IMembershipDatabase`, `account/MembershipAccountSource`. | Any Bukkit type, any database driver, any logic. It is the surface other plugins compile against. |
| `common` | Business logic: `MCMembershipProvider`, the four `IMembershipDatabase` backends and the central backend. | Any Bukkit type. It must stay runnable off a server. |
| `tools` | Pure-Java MCAgents AI tools and the reflective `AITool` adapter. | Any Bukkit type or MCAgents type at compile time. |
| `bukkit` | The shared Bukkit layer: bootstrap, `/membership` command and GUI, scheduler abstraction, MCAgents registration, config readers. | Paper-only or Folia-only API. It compiles against plain `spigot-api`. |
| `platforms/engine` | Platform detection, the Folia scheduler, `plugin.yml`, `config.yml` and the one distributed jar. | Logic duplicated from a module it bundles. |

## Compile scopes

The convention plugin wires the modules: `bukkit` gets `api` and `common` as `api` and
`tools` as `compileOnly`, and `platforms/engine` bundles all four once. `common` and
`tools` declare their own dependency on `api`. The MCLibs libraries (`plugin-libs-*`) are
`compileOnly` in the modules that use them: the MCLibs plugin provides them. A library the server provides is
`compileOnly`, and the plugin puts those on the test classpath too.

`spigot-api` and `folia-api` declare the same Gradle capability and cannot sit on one
classpath: `bukkit` compiles against `spigot-api` and `platforms/engine` against
`folia-api`.

## Adding a module

A new server flavour follows [Add a Platform](../skills/add-platform/SKILL.md);
a new database backend follows
[Add a Database Backend](../skills/add-database-backend/SKILL.md). A
new module is registered in `settings.gradle` and stated in
[[repository-map|Repository Map]] and
`wiki/information/architecture.md` in the
same commit.
