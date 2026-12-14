---
name: 2026-12-05 Update Agent Docs
description: Rebuilt AGENTS.md and .agents/ to follow the agent docs rules, moving the old rules, index, wiki and memory files into the new layout.
tags:
  - agents/history
  - area/agent-docs
date: 2026-12-05
related:
  - "[Maintain Agent Docs](../../../skills/maintain-agent-docs/SKILL.md)"
---

# 2026-12-05 Update Agent Docs

## Summary

The agent docs moved from the `index/`, `rules/`, `wiki/` and `memory/` folders to domain folders plus `skills/`, `state/`, `history/` and `decisions/`. No code, version or build file changed.

## Changes

- `AGENTS.md`: rewritten as the entry index with relative links.
- `.agents/architecture/`: `repository-map.md` moved from `wiki/context/`, `module-boundaries.md` moved from `rules/`.
- `.agents/integrations/reflection-integration.md`, `.agents/conventions/repository-conventions.md`: moved from `rules/` (the latter from `repository.md`).
- `.agents/gradle/gradle-build.md`, `.agents/gradle/publishing.md`: moved from `rules/build-and-test.md` and `rules/publishing.md`.
- `.agents/membership/membership-model.md`: moved from `wiki/domain/`.
- `.agents/ci/release-workflows.md`: created from `.github/workflows/`.
- `.agents/skills/`: four skills brought to the skill template; `release-a-version.md` and `maintain-agent-docs.md` created.
- `.agents/state/`: `project-status.md`, `open-work.md`, `known-issues.md` created.
- `.agents/decisions/`: index and records 0001 to 0006 created.
- `.agents/history/`: eleven task records and `repository-state.md` moved from `memory/`, dated entries; index created.
- Removed: `.agents/index/` (seven files), replaced by `AGENTS.md`; `.agents/memory/decisions/branch-convention-recovery.md`, a report on a past agent workflow failure that is not about this codebase.
- `.gitignore`: `.agents/plans/` added.

## Verification

- `./gradlew build`: not run.

## Agent Docs Updated

- [Maintain Agent Docs](../../../skills/maintain-agent-docs/SKILL.md): created.
- [[project-status]]: created.
