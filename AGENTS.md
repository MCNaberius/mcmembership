---
name: Agent Entry File
description: Entry point for AI agents working in mcmembership. Summarizes the repository and links to detailed docs, skills, current state, and history.
tags:
  - agents/entry
updated: 2026-12-24
---

# Agent Entry File

> [!info] Audience
> This file and everything under `.agents/` are written for AI agents working in this repository. Human-facing documentation lives in `README.md` and `wiki/`.

`mcmembership` builds MCMembership, a plugin that manages account-keyed memberships (subscriptions and titles) for SpigotMC, PaperMC and Folia from one universal jar. Every player's memberships belong to the player account. Other plugins compile against the published `api`, `common` and `bukkit` libraries.

## Tech Stack

- Java 25 toolchain, Gradle wrapper (Groovy DSL), the `io.github.mcengine.build-logic` convention plugin, Shadow for the server jar.
- Server API 26.4, `spigot-api`; the MCLibs libraries from GitHub Packages.
- Storage: SQLite, MySQL, PostgreSQL, MongoDB, plus a central server backend.
- JUnit tests in every module.

## Repository Map

| Path | Purpose |
|------|---------|
| `api/` | Published contracts and models. |
| `common/` | `MCMembershipProvider` (the one API file), cache and writes, database backends, central backend. |
| `tools/` | MCAgents AI tools. |
| `bukkit/` | The plugin on every server: entry point, command, GUI, config. Holds `plugin.yml` and `settings.yml`, and builds the server jar. |
| `skills/` | Skills for developers of other plugins, published on the website. |
| `.github/workflows/` | `publish.yml` and `release.yml`. |
| `wiki/`, `README.md` | Human documentation and release changelogs. |

## Key Boundaries

- `MCMembershipProvider` is the whole API and only delegates; the command, listener, AI tools and other plugins call it: [Decision 0008](.agents/decisions/0008-one-api-file.md).
- `MCMembershipPlugin` holds only what the server calls and hands it to `MCMembershipLifecycle`. Put API in `MCMembershipProvider`, never in the plugin class.
- Dependencies point one way, from `bukkit` down to `api`: [Module Boundaries](.agents/architecture/module-boundaries.md).
- Shared code comes from MCLibs and is never copied or shaded; MCAgents is never compiled against: [Module Boundaries](.agents/architecture/module-boundaries.md).
- Accounts are keyed by the pair of account type and UUID; the type namespace is open: [The Membership Model](.agents/membership/membership-model.md).
- Only `api`, `common` and `bukkit` are published: [Publishing](.agents/gradle/publishing.md).
- Every change is written to the log of MCLibs: `MembershipLogEntries` says what a call of `IMembershipDatabase` changed. Give a new storage function that changes something a case there, with a test, and never log a secret, chat text, a place or an item.

## External Integrations

- MCLibs (`MCEngine/mclibs`, required) provides the shared code, and MCAgents (optional) the AI, through the MCLibs `AgentService`: [Decision 0007](.agents/decisions/0007-shared-code-from-mclibs.md).
- MCMultiverse and MCRealm share the `accounts` table and are soft dependencies: [The Membership Model](.agents/membership/membership-model.md).
- MCEngine shared workflows and the `io.github.mcengine.build-logic` Gradle plugin: [Gradle Build and Test](.agents/gradle/gradle-build.md), [Release Workflows](.agents/ci/release-workflows.md).

## Documentation

### Architecture and Conventions

- [Repository Map](.agents/architecture/repository-map.md): layout, entry points, config blocks
- [Module Boundaries](.agents/architecture/module-boundaries.md): modules, direction, compile scopes
- [Repository Conventions](.agents/conventions/repository-conventions.md): conventions and prohibitions

### Domain

- [The Membership Model](.agents/membership/membership-model.md): account keys, expiry, cache

### Build and CI

- [Gradle Build and Test](.agents/gradle/gradle-build.md): commands, credentials, tests
- [Publishing](.agents/gradle/publishing.md): published libraries and the jar
- [Release Workflows](.agents/ci/release-workflows.md): Publish and Release workflows

## Skills

For changing this repository:

- [Build and Test](.agents/skills/build-and-test/SKILL.md): build, test, find the jar
- [Add a Provider Function](.agents/skills/add-provider-function/SKILL.md): new function of the API
- [Add a Database Backend](.agents/skills/add-database-backend/SKILL.md): new `database.type`
- [Add an AI Tool](.agents/skills/add-ai-tool/SKILL.md): new MCAgents tool
- [Release a Version](.agents/skills/release-a-version/SKILL.md): cut a `release/{version}` branch
- [Maintain Agent Docs](.agents/skills/maintain-agent-docs/SKILL.md): keep these docs current

For using the plugin from another one (published, public contract only):

- [mcmembership-check-membership](skills/mcmembership-check-membership/SKILL.md): read memberships
- [mcmembership-grant-membership](skills/mcmembership-grant-membership/SKILL.md): give or change one
- [mcmembership-revoke-membership](skills/mcmembership-revoke-membership/SKILL.md): take one away

## State and History

- [Project Status](.agents/state/project-status.md): current state of the repository
- [Open Work](.agents/state/open-work.md): in-progress and planned work
- [Known Issues](.agents/state/known-issues.md): known bugs and limitations
- [History Index](.agents/history/history-index.md): chronological record of changes
- [Decisions Index](.agents/decisions/decisions-index.md): significant technical decisions

## Working Rules

- Before starting a task, read Project Status and Open Work.
- After changing the repository, update the affected `.agents/` files and add a history entry, as described in [Maintain Agent Docs](.agents/skills/maintain-agent-docs/SKILL.md).
