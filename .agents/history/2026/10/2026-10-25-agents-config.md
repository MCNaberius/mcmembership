---
name: 2026-10-25 Agents Config
description: Record of the agents block (model and token, global by default) that resolves against MCAgents' own agents.model and agents.token.
tags:
  - agents/history
  - area/bukkit
date: 2026-10-25
---

# 2026-10-25 Agents Config

*Opened on project version 1.2.0; closed on 1.3.0.*

## Goal

MCMembership's AI agent work runs on a model and an OpenRouter key chosen in its own
`config.yml`, and by default shares whatever MCAgents is configured with, so the owner
sets the model and key once for the whole server.

## Objective

* `config.yml` (all four platform copies) carries `agents.model: global` and
  `agents.token: global`.
* `AgentsSettings` reads the block; a `global` value resolves at runtime from MCAgents'
  `getAgentsModel()` / `getAgentsToken()` (MCAgents 6.2.0) by reflection, with no compile
  dependency on MCAgents.
* `AbstractMCMembershipPlugin` exposes `getAgentsSettings()`, `getAgentsModel()` and
  `getAgentsToken()`.
* `./gradlew build` passes; the chain merges in order and Publish/Release are green.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| What `global` resolves against | MCAgents 6.2.0's public `getAgentsModel()` / `getAgentsToken()` on its plugin class, looked up on every call. |
| MCAgents older than 6.2.0 | Fall back to the provider's `getDefaultModel()` / `getServerApiKey()`, which give the same values. |
| A non-global value | Used as written; the model is lower-cased (`{platform}/{model}`). |
| Where the reflection lives | `bukkit/agents`, beside `MCAgentsToolRegistrar`, because a reflective binding stays inside the package that owns that surface. |
| Prompts | MCMembership sends no prompts of its own today; the getters are what later agent work reads. |
| Version | `1.3.0`: a new configuration block, no break. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Task record | `chore/agents-config-plan` | #32 |
| 2 | Agents block with global fallback | `feat/agents-config` | #33 |
| 3 | Release | `release/1.3.0` | #34 |

## Entries

### Task 1 — chore/agents-config-plan

Record created before any of the work, with the task list above. Nothing else changed.

### Task 2 — feat/agents-config

`bukkit/config/AgentsSettings` reads `agents.model` / `agents.token` (default `global`,
model lower-cased). `bukkit/agents/MCAgentsGlobal` resolves `global` from MCAgents'
`getAgentsModel()` / `getAgentsToken()`, falling back to the provider's `getDefaultModel()` /
`getServerApiKey()` on an MCAgents older than 6.2.0; it sits beside `MCAgentsToolRegistrar`
because a reflective binding stays in the package that owns the surface. The plugin exposes
`getAgentsSettings()`, `getAgentsModel()` and `getAgentsToken()` and logs the model on enable
(never the key). MCMembership sends no prompts, so nothing calls the getters yet.
All four `config.yml` copies gained the block; `wiki/information/configuration.md`,
`architecture.md` and `.agents/wiki/context/repository-map.md` describe it. Tests:
`AgentsSettingsTest` (4) and `MCAgentsGlobalTest` (3); `./gradlew build` passes with 49 tests.
Next: the release task.

### Task 3 — release/1.3.0

Owner-approved minor bump: `project-version` 1.2.0 → 1.3.0 in `gradle.properties`.
`wiki/logs/1/3/0/CHANGELOG.md` records #32 and #33, with its row at the top of
`.agents/index/logs-index.md`. The version stated in `wiki/information/api.md` and
`.agents/wiki/context/repository-map.md` moved with it. `./gradlew build` passes.

## State

**Done.** Closed on version 1.3.0. The chain merges in order #32 to #34; merging #34 runs
Publish, which tags `v1.3.0`, then Release, which attaches `MCMembership-1.3.0.jar`.
