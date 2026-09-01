---
name: agents-index
description: Index of MCMembership's local instruction set — the rules that apply to this repository and nothing else.
---

# Agents Index

**Scope:** `.agents/rules/`
**Parent:** [`root-index.md`](root-index.md)

## Rules

| File | Purpose |
|---|---|
| [`../rules/repository.md`](../rules/repository.md) | The hub — mode, shared-set resolution, project conventions, what must not be introduced. |
| [`../rules/module-boundaries.md`](../rules/module-boundaries.md) | The seven modules, the one-way dependency direction, and the compile scopes that keep the jar correct. |
| [`../rules/reflection-integration.md`](../rules/reflection-integration.md) | MCIdentity and platform detection are bound at runtime, never compiled against, and always degrade to empty. |
| [`../rules/build-and-test.md`](../rules/build-and-test.md) | Wrapper commands, the JDK 25 toolchain, the existing tests, and what must pass before a commit. |
| [`../rules/publishing.md`](../rules/publishing.md) | The three published libraries, the one distributed jar, and the credentials each needs. |

Any file added to or removed from `.agents/rules/` is reflected in this table in the same
commit. This index lists local files only; the shared set is reached through
[`root-index.md`](root-index.md).
