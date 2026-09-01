---
name: module-boundaries
description: The seven modules, the one-way dependency direction between them, and which module is allowed to depend on what.
---

# Module Boundaries

Seven Gradle modules, one direction of dependency. The layering is what lets a single
shared implementation back three server platforms, so a change that crosses it is a change
to the architecture, not a convenience.

## The direction

```
api ← common ← bukkit ← { platforms:spigotmc, platforms:papermc, platforms:foliamc } ← platforms:engine
```

Dependencies point left only. A module never depends on a module to its right, and no two
modules on the same rung depend on each other — the three platform modules are siblings and
must stay mutually unaware.

## What each module may contain

| Module | Contains | Must not contain |
|---|---|---|
| `api` | Interfaces and immutable models — `Membership`, `AccountTypes`, `IMembershipDatabase`, `IdentitySource`, `IdentityBindingListener`. | Any Bukkit type, any database driver, any logic. It is the integration surface other plugins compile against. |
| `common` | Business logic — `MCMembershipManager`, `MCMembershipProvider`, and the four `IMembershipDatabase` backends. | Any Bukkit type. It must stay runnable off a server. |
| `bukkit` | The shared Bukkit layer — plugin bootstrap, `/membership` command and GUI, scheduler abstraction, MCIdentity bridge. | Paper-only or Folia-only API. It compiles against plain `spigot-api`, the common denominator. |
| `platforms/{spigotmc,papermc,foliamc}` | One entry point, and the scheduler that platform needs. | Business logic of any kind. If it is not platform-specific, it belongs in `bukkit` or lower. |
| `platforms/engine` | Platform detection, scheduler installation, and the shading that produces the one distributed jar. | Logic duplicated from a module it bundles. |

## Compile scopes are part of the boundary

* Shared modules are `compileOnly project(':…')` in `bukkit` and in the three platform
  modules — their code is provided at runtime by the engine jar, which shades each shared
  module exactly once. Switching one of these to `implementation` silently duplicates
  classes in the universal jar.
* `platforms/engine` alone declares the shared modules and the three platform entry points
  as `implementation`, because it is the module that shades them.
* `compileOnly` is not inherited by the test classpath, so every module re-declares what
  its tests need as `testImplementation`. Follow that pattern rather than widening the main
  scope to satisfy a test.

## Server APIs are mutually exclusive

`spigot-api`, `paper-api`, and `folia-api` all declare the same
`org.spigotmc:spigot-api` Gradle capability and cannot sit on one classpath. `bukkit`
compiles against `spigot-api`; `platforms/engine` and `platforms/foliamc` compile against
`folia-api`, the superset. Do not add a second server API to a module to reach one class —
reach it reflectively instead, per
[`reflection-integration.md`](reflection-integration.md).

## Adding a module

A new platform follows [`../wiki/sop/adding-a-platform.md`](../wiki/sop/adding-a-platform.md);
a new database backend follows
[`../wiki/sop/adding-a-database-backend.md`](../wiki/sop/adding-a-database-backend.md). Any
new module is registered in `settings.gradle` and stated in
[`../wiki/context/repository-map.md`](../wiki/context/repository-map.md) and
[`../../wiki/information/architecture.md`](../../wiki/information/architecture.md) in the
same commit — `{shared}/rules/change-propagation.md`.
