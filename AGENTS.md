---
name: Agent Entry File
description: Summary of the MCMembership repository and the links to its detailed agent files.
---

# MCMembership

MCMembership is a Java 25 Gradle multi-module plugin that manages account-keyed
memberships (subscriptions and titles) for SpigotMC, PaperMC and Folia from one universal
jar. Every player's memberships belong to the player account. Branching, commits, pull
requests and the plan workflow follow the owner's shared conventions and are not restated
here.

## Modules

| Module | Role |
|---|---|
| `api` | Published contracts and models. |
| `common` | Membership manager, provider, database backends and central backend. |
| `tools` | MCAgents AI tools, bound reflectively. |
| `bukkit` | Shared Bukkit layer: bootstrap, command, GUI, scheduler, config. |
| `platforms/spigotmc`, `papermc`, `foliamc` | Thin per-platform entry points. |
| `platforms/engine` | Platform detection and the one distributed jar. |

## Key boundaries

* Dependencies point one way, from the platforms down to `api`.
* MCAgents and the server flavour are bound by reflection and never compiled against.
* Accounts are keyed by the pair of account type and UUID; the type namespace is open.

## Where to read next

| Need | File |
|---|---|
| Every index | [`.agents/index/root-index.md`](.agents/index/root-index.md) |
| Orientation and layout | [`.agents/wiki/context/repository-map.md`](.agents/wiki/context/repository-map.md) |
| Code conventions and prohibitions | [`.agents/rules/repository.md`](.agents/rules/repository.md) |
| Modules and compile scopes | [`.agents/rules/module-boundaries.md`](.agents/rules/module-boundaries.md) |
| Reflective integrations | [`.agents/rules/reflection-integration.md`](.agents/rules/reflection-integration.md) |
| Build, credentials, tests | [`.agents/rules/build-and-test.md`](.agents/rules/build-and-test.md) |
| Published libraries and the jar | [`.agents/rules/publishing.md`](.agents/rules/publishing.md) |
| Membership domain model | [`.agents/wiki/domain/membership-model.md`](.agents/wiki/domain/membership-model.md) |
| Adding a platform | [`.agents/wiki/sop/adding-a-platform.md`](.agents/wiki/sop/adding-a-platform.md) |
| Adding a database backend | [`.agents/wiki/sop/adding-a-database-backend.md`](.agents/wiki/sop/adding-a-database-backend.md) |
| Prior task records | [`.agents/index/memory-index.md`](.agents/index/memory-index.md) |
