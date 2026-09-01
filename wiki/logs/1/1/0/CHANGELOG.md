# Changelog — 1.1.0

*Documentation release: MCMembership adopts the shared agent instruction set and
restructures its documentation. No source or build change; `project-version` stays
`1.1.0`.*

## Added

- **`AGENTS.md`** — the agent entry point: the `lxagents-agents-base` connector bootstrap,
  the auto-activation contract, the trigger table, the reading and routing protocol, the
  discovery-protocol gate, and the version and session-link rules.
- **`.agents/rules/`** — five repository-specific rules: `repository` (the hub),
  `module-boundaries`, `reflection-integration`, `build-and-test`, and `publishing`.
- **`.agents/wiki/`** — agent knowledge: `context/repository-map`,
  `sop/adding-a-platform`, `sop/adding-a-database-backend`, and
  `domain/membership-model`.
- **`.agents/index/`** — six indexes routing the instruction set, both wiki trees, memory,
  and the logs, with an empty (and deliberate) shared-override table.
- **`.agents/memory/`** — seed state and the setup task record.
- **`wiki/information/overview.md`**, **`wiki/information/configuration.md`**, and
  **`wiki/environments/setup.md`** — pages built from detail relocated out of `README.md`.
- **`wiki/logs/`** — this changelog, and the version directory shape for future releases.
- **`.claude/CLAUDE.md`** — a single import of the root `AGENTS.md`, so Claude Code
  activates the same instructions every other agent reads. It holds no instruction content
  of its own.

## Changed

- **Documentation moved into the mandated tree.** `wiki/system.md` →
  `wiki/information/architecture.md`, `wiki/requirements.md` →
  `wiki/information/requirements.md`, `wiki/api.md` → `wiki/information/api.md`, and
  `wiki/environment.md` → `wiki/environments/env.md`. Cross-links updated.
- **`README.md`** reduced to an overview — description, features, quick start,
  documentation entry points, an agent note, and the licence. Its configuration reference,
  build instructions, and command table now live in `wiki/`.

## Removed

- **`INDEX.md`** — an `INDEX.md` is forbidden anywhere in the repository. Its module
  descriptions were folded into `.agents/wiki/context/repository-map.md` and its
  documentation list into `.agents/index/project-wiki-index.md` before removal.
