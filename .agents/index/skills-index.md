---
name: Skills Index
description: Index of MCMembership's repeatable tasks, each written as ordered steps an agent follows.
---

# Skills Index

**Scope:** `.agents/skills/`
**Parent:** [`root-index.md`](root-index.md)

| Skill | Use when |
|---|---|
| [`add-database-backend.md`](../skills/storage/add-database-backend.md) | A new `database.type` backend must implement `IMembershipDatabase`. |
| [`add-platform.md`](../skills/platforms/add-platform.md) | A server flavour needs its own module, scheduler or detection marker. |
| [`add-ai-tool.md`](../skills/tools/add-ai-tool.md) | A new read-only MCAgents AI tool is added to `tools`. |
| [`bind-reflective-type.md`](../skills/integrations/bind-reflective-type.md) | Code must reach a new MCAgents or server flavour type. |

Any file added to or removed from `.agents/skills/` is reflected in this index in the same
commit.
