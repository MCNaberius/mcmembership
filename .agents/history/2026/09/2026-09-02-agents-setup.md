---
name: 2026-09-02 Agent Instruction System Setup
description: Task record for setting up MCMembership's agent instruction, knowledge, and memory system.
tags:
  - agents/history
  - area/agents
date: 2026-09-02
---

# 2026-09-02 Agent Instruction System Setup

**Goal.** Give MCMembership a working agent instruction system, so every session activates
the same standing orders instead of improvising.
**Objective.** A Mode B consuming repository: `AGENTS.md` plus `.agents/`, resolving the
shared set through the `lxagents-agents-base` connector, with no shared content copied in.
**Detail.** Project version untouched at `1.1.0`. Existing MIT licence kept. Branch named
per the shared convention, not a tool preset. Push only — no pull request.

## Tasks

| # | Title | Scope | Repository | Branch | Files / areas | PR |
|---|---|---|---|---|---|---|
| 1 | Agent instruction system setup | Scaffold the instruction, knowledge, and memory system per the shared `agents-setup` procedure | `MCNaberius/mcmembership` | `docs/agents-setup` | `AGENTS.md`, `.agents/**`, `wiki/**`, `README.md`, `INDEX.md` | — (none requested) |

The setup procedure runs as one task on one branch by design; the task-record-as-task-1
pattern in `{shared}/planning/task-workflow.md` §B applies from the **next** request
onward.

### Task 1 — docs/agents-setup

**Landed.**

* `AGENTS.md` — connector bootstrap verbatim, auto-activation contract, trigger table
  mirroring the shared table row-for-row with seven local rows appended, reading order,
  routing protocol, iron rule, placement, the discovery-protocol block, the version rule,
  and the no-session-links rule.
* `.agents/rules/` — `repository` (hub, mode, conventions), `module-boundaries` (the
  one-way dependency direction and compile scopes), `reflection-integration` (MCIdentity
  and platform detection, degrade-to-empty), `build-and-test` (verified commands and the
  pre-commit checklist), `publishing` (three libraries, one jar).
* `.agents/wiki/` — `context/repository-map`, the two SOPs, and the membership domain
  model.
* `.agents/index/` — `root-index` (empty override table), `agents-index`,
  `agent-wiki-index`, `project-wiki-index`, `memory-index`, `logs-index`.
* `wiki/` — `system.md` → `information/architecture.md`, `requirements.md` →
  `information/requirements.md`, `api.md` → `information/api.md`, `environment.md` →
  `environments/env.md`; new `information/overview.md`,
  `information/configuration.md`, `environments/setup.md`; `README.md` cut back to an
  overview; `wiki/logs/1/1/0/CHANGELOG.md` opened.
* `INDEX.md` deleted, its content relocated into the repository map and the project wiki
  index.

**Decisions.**

* **Mode B**, because the `lxagents-agents-base` connector resolves. No `git/`, `planning/`,
  `prompts/`, or `creators/` folder exists locally, and none may be created.
* **No overrides.** Every shared rule applies unchanged.
* **Version stays `1.1.0`**; the first log directory is `wiki/logs/1/1/0/`.
* **Licence untouched** — MIT, MCNaberius, 2026, already correct.
* **Branch `docs/agents-setup`.** The session opened on `claude/agent-instruction-system-s8ockr`,
  which violates the branching strategy twice over — a tool-preset prefix and a generated
  suffix — so it was deleted (it had no commits of its own and had never reached the remote)
  and recreated from `origin/master` under the convention.
* **Four optional instruction files were selected by the user** from the §1.5 proposal:
  the two rule pairs and both agent-wiki groups. Nothing was proposed and left uncreated.
* **INDEX.md folded in and removed**, and the flat `wiki/` pages moved into the mandated
  folder shape, both on the user's explicit selection.

**Verified.** `./gradlew build` passed before and after the documentation changes — 7 test
classes green, `MCMembership-1.1.0.jar` exported. No source file was touched by this task.

**What the next task depends on.** The indexes are the contract: a file added to `.agents/`
or `wiki/` updates its owning index in the same commit. There is no CI, so
`.agents/rules/build-and-test.md` is the only gate before a commit.
