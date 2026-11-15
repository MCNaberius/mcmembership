---
name: logs-index
description: Release history of MCMembership under wiki/logs/, newest version first.
---

# Logs Index

**Scope:** `wiki/logs/`
**Parent:** [`root-index.md`](root-index.md)

## Versions

| Version | Summary | Files |
|---|---|---|
| [`2.1.0`](../../wiki/logs/2/1/0/CHANGELOG.md) | Registers every membership account in the shared `accounts` table and soft depends on MCMultiverse and MCRealm. | `CHANGELOG.md` |
| [`2.0.0`](../../wiki/logs/2/0/0/CHANGELOG.md) | Keys every membership to the player account and stops reading MCIdentity, which moved to profession wearing. | `CHANGELOG.md` |
| [`1.8.0`](../../wiki/logs/1/8/0/CHANGELOG.md) | Names a permission node for every AI tool, so MCAgents offers a player only the tools they may use. | `CHANGELOG.md` |
| [`1.7.0`](../../wiki/logs/1/7/0/CHANGELOG.md) | The build applies the shared `io.github.mcengine.build-logic` Gradle convention plugin. | `CHANGELOG.md` |
| [`1.6.0`](../../wiki/logs/1/6/0/CHANGELOG.md) | Declares `mcnaberius.mcmembership.command.use` for `/membership` and splits the largest classes by responsibility. | `CHANGELOG.md` |
| [`1.5.0`](../../wiki/logs/1/5/0/CHANGELOG.md) | Adds `database.type: central`, keeping memberships on the central server through the shared `central_server` block. | `CHANGELOG.md` |
| [`1.4.0`](../../wiki/logs/1/4/0/CHANGELOG.md) | Reads each of the nine `agents` modalities on its own and resolves `global` from MCAgents 6.3.0. | `CHANGELOG.md` |
| [`1.3.0`](../../wiki/logs/1/3/0/CHANGELOG.md) | Adds the `agents` block — `agents.model` / `agents.token`, `global` by default, resolved from MCAgents' own settings. | `CHANGELOG.md` |
| [`1.2.0`](../../wiki/logs/1/2/0/CHANGELOG.md) | Adds two read-only MCAgents AI tools for a player's own memberships, moves to the Minecraft 26.3 server APIs, and publishes only after a `release/{version}` pull request merges. | `CHANGELOG.md` |
| [`1.1.0`](../../wiki/logs/1/1/0/CHANGELOG.md) | Adopts the shared agent instruction set and restructures the documentation tree; no source or build change. | `CHANGELOG.md` |

A new version directory is a version claim and is created only with explicit user approval.
A released log is never rewritten — corrections go in the next version's log. Every version
added updates this table in the same commit, newest first.
