---
name: memory-tasks-claude-md-import
description: Task record for pointing Claude Code at the root AGENTS.md through a .claude/CLAUDE.md import rather than a second copy.
---

# Task — Claude Code Instruction Import

**Goal.** Let Claude Code activate this repository's instructions without creating a second
set of them.
**Objective.** `.claude/CLAUDE.md` exists and contains an import of `../AGENTS.md` plus the
comment explaining why it is only an import — no instruction content of its own.
**Detail.** The file content is specified verbatim by the user. Nothing in `AGENTS.md` is
copied. The chain stacks on `docs/agents-setup`, which is where `AGENTS.md` lives; it is
unmerged, so the import target does not exist on `master` yet. Pull requests are opened and
merged in order — both gates granted explicitly.

## Tasks

| # | Title | Scope (one line) | Repository | Branch | Files / areas | PR |
|---|---|---|---|---|---|---|
| 1 | Task record | This record, written before the work | `MCNaberius/mcmembership` | `chore/claude-md-import-plan` | `.agents/memory/tasks/claude-md-import.md` | |
| 2 | The import file | Create `.claude/CLAUDE.md` and state the directory in the repository map | `MCNaberius/mcmembership` | `docs/claude-md-import` | `.claude/CLAUDE.md`, `.agents/wiki/context/repository-map.md` | |
| 3 | Release | Log the change against 1.1.0 and close this record | `MCNaberius/mcmembership` | `chore/claude-md-import-release` | `wiki/logs/1/1/0/CHANGELOG.md`, this file | |

The chain sits on top of `docs/agents-setup`, which carries the instruction system itself
and merges first as pull request 1 of 4.

### Task 1 — chore/claude-md-import-plan

**Landed.** This record, with the plan above written before any of it was built.

**Decisions.**

* **An import, never a copy.** Claude Code reads `CLAUDE.md` and does not read `AGENTS.md`;
  every other agent reads `AGENTS.md` directly. One file imported by the other means the
  two cannot disagree. A pasted copy is exactly what `{shared}/rules/shared-instructions.md`
  and the duplicate audit exist to prevent — it goes stale and then silently overrides the
  original.
* **The import path is `../AGENTS.md`,** relative to `.claude/CLAUDE.md` rather than to the
  repository root. `@AGENTS.md` would resolve to `.claude/AGENTS.md`, which does not exist.
* **`.claude/` is not an indexed scope.** The indexes own `.agents/` and `wiki/`; a tool
  configuration directory belongs to neither, so it gets no index row. It is stated in the
  repository map instead, which is where an agent looks for what lives where.
* **Stacked, not branched from `master`.** The import target only exists on
  `docs/agents-setup`.

**What the next task depends on.** Nothing beyond this record; task 2 writes the file
exactly as specified.
