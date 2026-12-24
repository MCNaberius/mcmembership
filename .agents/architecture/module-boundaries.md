---
name: Module Boundaries
description: The five Gradle modules, the one-way dependency direction between them, and the compile scopes that keep the universal jar correct.
tags:
  - agents/domain
  - area/architecture
related:
  - "[[repository-map]]"
  - "[[publishing]]"
source-paths:
  - settings.gradle
  - api/
  - common/
  - tools/
  - bukkit/
  - platforms/
updated: 2026-12-24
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
| `common` | `MCMembershipProvider` (the whole API, delegates only), `MembershipCache`, `MembershipChanges`, the four `IMembershipDatabase` backends and the central backend. | Any Bukkit type. It must stay runnable off a server. |
| `tools` | Pure-Java AI tools, each an MCLibs `AgentTool`. | Any Bukkit type or MCAgents type. |
| `bukkit` | The shared Bukkit layer: `MCMembershipLifecycle`, which the plugin class starts, `/membership` command and GUI, database selection, config readers. | Paper-only or Folia-only API. It compiles against plain `spigot-api`. |
| `platforms/engine` | `plugin.yml`, `config.yml` and the one distributed jar. | Code. |

## Compile scopes

The convention plugin wires the modules: `bukkit` gets `api` and `common` as `api` and
`tools` as `compileOnly`, and `platforms/engine` bundles all four once. `common` and
`tools` declare their own dependency on `api`. The MCLibs libraries (`plugin-libs-*`) are
`compileOnly` in the modules that use them: the MCLibs plugin provides them. A library the server provides is
`compileOnly`, and the plugin puts those on the test classpath too.

## MCLibs and MCAgents

MCLibs is a hard dependency: scheduling, the shared `accounts` table, the central server
client, head textures and the agent contract come from it. It is never shaded, and no copy
of its code is kept here.
MCAgents is optional: it registers the MCLibs `AgentService` with the server, and
`AgentServices` finds it there. No MCAgents artifact is on the build. See
[[0007-shared-code-from-mclibs]].

## Adding a module

A new database backend follows
[Add a Database Backend](../skills/add-database-backend/SKILL.md). A
new module is registered in `settings.gradle` and stated in
[[repository-map|Repository Map]] and
`wiki/information/architecture.md` in the
same commit.
