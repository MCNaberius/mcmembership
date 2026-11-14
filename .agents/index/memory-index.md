---
name: memory-index
description: Index of MCMembership's memory — current repository state and the task records to continue rather than restart.
---

# Memory Index

**Scope:** `.agents/memory/`
**Parent:** [`root-index.md`](root-index.md)

## State

| File | Purpose |
|---|---|
| [`../memory/state/repository-state.md`](../memory/state/repository-state.md) | The repository's current known state — stack, what the instruction system contains, what is not built, and the next step. |

## Decisions

| File | Purpose |
|---|---|
| [`../memory/decisions/branch-convention-recovery.md`](../memory/decisions/branch-convention-recovery.md) | Why the MCIdentity-optional work first landed on a tool-named branch, and the decision to rebuild it as a stack — the auto-activation diagnostic report. |

## Tasks

| File | Purpose |
|---|---|
| [`../memory/tasks/agents-config.md`](../memory/tasks/agents-config.md) | Record of the `agents` block — `agents.model` / `agents.token`, `global` by default, resolved from MCAgents' own settings. |
| [`../memory/tasks/agents-setup.md`](../memory/tasks/agents-setup.md) | Record of the agent instruction system setup — goal, decisions, what landed, and what follows from it. |
| [`../memory/tasks/central-backend.md`](../memory/tasks/central-backend.md) | Record of the `database.type: central` backend — memberships on the central server through the shared `central_server` block. |
| [`../memory/tasks/claude-md-import.md`](../memory/tasks/claude-md-import.md) | Record of pointing Claude Code at the root `AGENTS.md` through an import instead of a second copy. |
| [`../memory/tasks/mcidentity-optional.md`](../memory/tasks/mcidentity-optional.md) | Record of making MCIdentity optional — identity binding when it is installed, player binding when it is not — with the platform API bump that shipped alongside it. |
| [`../memory/tasks/plugin-refactor.md`](../memory/tasks/plugin-refactor.md) | Record of the command permission audit, the single-responsibility refactor, and the 1.6.0 release. |
| [`../memory/tasks/plugin-unification.md`](../memory/tasks/plugin-unification.md) | Record of the shared release workflows, Minecraft 26.3 support, the MCAgents tools sub-project, the release-branch Publish gate and the 1.2.0 release — closed. |
| [`../memory/tasks/gradle-plugin-adoption.md`](../memory/tasks/gradle-plugin-adoption.md) | Record of moving the root build onto the shared `io.github.mcengine.build-logic` convention plugin; closes with release 1.7.0. |
| [`../memory/tasks/tool-permissions.md`](../memory/tasks/tool-permissions.md) | Record of giving every AI tool a permission node for MCAgents to filter by; closes with release 1.8.0. |
| [`../memory/tasks/profession-wearing.md`](../memory/tasks/profession-wearing.md) | Record of keying every membership to the player account after MCIdentity moved to profession wearing; closes with release 2.0.0. |
| [`../memory/tasks/shared-accounts.md`](../memory/tasks/shared-accounts.md) | Record of registering every membership account in the shared `accounts` table and soft depending on MCMultiverse and MCRealm; closes with release 2.1.0. |

This index is read at the start of **every** session; load only the rows whose scope matches
the request. Any file added to or removed from `.agents/memory/` is reflected here in the
same commit. Memory is local and is never written to the shared set.
