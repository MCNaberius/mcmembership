---
name: Agent Entry File
description: Entry point for AI agents working in mcmembership. Summarizes the repository and links to detailed docs, skills, current state, and history.
tags:
  - agents/entry
updated: 2026-12-05
---

# Agent Entry File

> [!info] Audience
> This file and everything under `.agents/` are written for AI agents working in this repository. Human-facing documentation lives in `README.md` and `wiki/`.

`mcmembership` builds MCMembership, a plugin that manages account-keyed memberships (subscriptions and titles) for SpigotMC, PaperMC and Folia from one universal jar. Every player's memberships belong to the player account. Other plugins compile against the published `api`, `common` and `bukkit` libraries.

## Tech Stack

- Java 25 toolchain, Gradle wrapper (Groovy DSL), the `io.github.mcengine.build-logic` convention plugin, Shadow for the engine jar.
- Server API 26.3: `spigot-api` for `bukkit`, `paper-api`, `folia-api`.
- Storage: SQLite, MySQL, PostgreSQL, MongoDB, plus a central server backend.
- JUnit tests in every module.

## Repository Map

| Path | Purpose |
|------|---------|
| `api/` | Published contracts and models. |
| `common/` | Membership manager, provider, database backends, central backend. |
| `tools/` | MCAgents AI tools, bound reflectively. |
| `bukkit/` | Shared Bukkit layer: bootstrap, command, GUI, scheduler, config. |
| `platforms/{spigotmc,papermc,foliamc}/` | Thin per-platform entry points. |
| `platforms/engine/` | Platform detection and the one distributed jar. |
| `.github/workflows/` | `publish.yml` and `release.yml`. |
| `wiki/`, `README.md` | Human documentation and release changelogs. |

## Key Boundaries

- Dependencies point one way, from the platforms down to `api`: [Module Boundaries](.agents/architecture/module-boundaries.md).
- MCAgents and the server flavour are bound by reflection and never compiled against: [Reflection Integration](.agents/integrations/reflection-integration.md).
- Accounts are keyed by the pair of account type and UUID; the type namespace is open: [The Membership Model](.agents/membership/membership-model.md).
- Only `api`, `common` and `bukkit` are published: [Publishing](.agents/gradle/publishing.md).

## External Integrations

- MCAgents (optional) is reached by reflection: [Reflection Integration](.agents/integrations/reflection-integration.md).
- MCMultiverse and MCRealm share the `accounts` table and are soft dependencies: [The Membership Model](.agents/membership/membership-model.md).
- MCEngine shared workflows and the `io.github.mcengine.build-logic` Gradle plugin: [Gradle Build and Test](.agents/gradle/gradle-build.md), [Release Workflows](.agents/ci/release-workflows.md).

## Documentation

### Architecture and Conventions

- [Repository Map](.agents/architecture/repository-map.md): layout, entry points, config blocks
- [Module Boundaries](.agents/architecture/module-boundaries.md): modules, direction, compile scopes
- [Repository Conventions](.agents/conventions/repository-conventions.md): conventions and prohibitions

### Domain and Integrations

- [The Membership Model](.agents/membership/membership-model.md): account keys, expiry, cache
- [Reflection Integration](.agents/integrations/reflection-integration.md): MCAgents and platform detection

### Build and CI

- [Gradle Build and Test](.agents/gradle/gradle-build.md): commands, credentials, tests
- [Publishing](.agents/gradle/publishing.md): published libraries and the jar
- [Release Workflows](.agents/ci/release-workflows.md): Publish and Release workflows

## Skills

- [Add a Database Backend](.agents/skills/storage/add-database-backend.md): new `database.type`
- [Add a Platform](.agents/skills/platforms/add-platform.md): new or changed platform module
- [Add an AI Tool](.agents/skills/tools/add-ai-tool.md): new MCAgents tool
- [Bind a Reflective Type](.agents/skills/integrations/bind-reflective-type.md): reach a new type by reflection
- [Release a Version](.agents/skills/release/release-a-version.md): cut a `release/{version}` branch
- [Maintain Agent Docs](.agents/skills/agent-docs/maintain-agent-docs.md): keep these docs current

## State and History

- [Project Status](.agents/state/project-status.md): current state of the repository
- [Open Work](.agents/state/open-work.md): in-progress and planned work
- [Known Issues](.agents/state/known-issues.md): known bugs and limitations
- [History Index](.agents/history/history-index.md): chronological record of changes
- [Decisions Index](.agents/decisions/decisions-index.md): significant technical decisions

## Working Rules

- Before starting a task, read Project Status and Open Work.
- After changing the repository, update the affected `.agents/` files and add a history entry, as described in [Maintain Agent Docs](.agents/skills/agent-docs/maintain-agent-docs.md).
