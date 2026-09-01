---
name: root-index
description: Router for MCMembership's local instruction system — every local index, the shared router, and the override table.
---

# Root Index

## Child Indexes

| Index | Scope | Load when |
|---|---|---|
| [`agents-index.md`](agents-index.md) | This repository's instruction set (`.agents/rules/`) | You need a rule specific to MCMembership. |
| `{shared}/index/root-index.md` | The shared instruction set, over the `lxagents-agents-base` connector | You need a branching, commit, pull request, planning, or creator convention. |
| [`agent-wiki-index.md`](agent-wiki-index.md) | `.agents/wiki/` agent knowledge | You need orientation, an SOP, or a domain guideline written for agents. |
| [`project-wiki-index.md`](project-wiki-index.md) | `wiki/` human documentation | You need to read or write documentation a person will read. |
| [`memory-index.md`](memory-index.md) | `.agents/memory/` dynamic state | You need prior task state or must record progress. |
| [`logs-index.md`](logs-index.md) | `wiki/logs/` versioned change logs | You need release history or must record a change. |

## Shared Overrides

| `name` | Local file | Replaces | Why |
|---|---|---|---|

No overrides — this repository uses the shared set unchanged.

## Notes

* This file lists **indexes only** — never rules, never leaf content. Adding, removing, or
  renaming an index updates this table in the same commit; adding or dropping an override
  updates the override table in the same commit.
* Read exactly one branch per task, plus [`memory-index.md`](memory-index.md).
