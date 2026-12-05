---
name: 2026-11-14 Profession Wearing
description: Record of keying every membership to the player account, now that MCIdentity is one character per player wearing a profession.
tags:
  - agents/history
  - area/bukkit
date: 2026-11-14
---

# 2026-11-14 Profession Wearing

**Status:** done, merged through release 2.0.0

## Goal

MCIdentity 5.0.0 replaced identities with profession wearing: one character per player
UUID, wearing one profession at a time. Memberships are no longer split per identity, so
MCMembership keys every membership to the player account and stops reading MCIdentity.

## Objective

* Every membership is keyed `account_type = player`, `account_uuid` = the player UUID; the
  `(account_type, account_uuid)` key stays in every table and API contract.
* `MembershipAccountBinder` always binds `MembershipAccountSource.players()` and registers
  `MCMembershipPlayerListener`, which warms the cache on join and evicts it on quit.
* `MCMembershipIdentityListener`, the `api.identity` and `bukkit.identity` packages,
  `MembershipAccountSource.identities` and `AccountTypes.IDENTITY` are removed.
* Every platform `plugin.yml` declares `softdepend: [MCAgents]`.
* The build passes; the chain merges in order and Publish and Release are green.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Listen to the profession change events | No. The cache is keyed by the player, so a profession change leaves nothing to clear. |
| Legacy identity memberships | None kept. Nothing is in production, so no migration or fallback. |
| Version | `2.0.0`: the `api` contract loses `AccountTypes.IDENTITY`, `IdentitySource` and `IdentityBindingListener`. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Task record | `plan/profession-wearing` | #49 |
| 2 | Key memberships to the player | `refactor/profession-wearing` | #50 |
| 3 | Release | `release/2.0.0` | #51 |

## Progress

### Task 1, plan/profession-wearing

* Added this record and its memory index row.
* Next: task 2 removes the MCIdentity binding.

### Task 2, refactor/profession-wearing

* `MembershipAccountBinder` always registers `MCMembershipPlayerListener` (warm on join,
  evict on quit) and returns `MembershipAccountSource.players()`.
* Deleted `MCMembershipIdentityListener`, `api/identity/` (`IdentitySource`,
  `IdentityBindingListener`), `bukkit/identity/` (`MCIdentityBridge`, `MCIdentityEvents`,
  `LookupFailureLog`) and its test; removed `MembershipAccountSource.identities` and
  `AccountTypes.IDENTITY`.
* The AI tools answer "Memberships are not ready yet" and "You have no player account yet"
  instead of the identity wording.
* Every platform `plugin.yml` declares `softdepend: [MCAgents]`, and the descriptor tests
  check that line.
* Local run: bukkit 17, api 3, common 5, tools 9 tests pass.
* Docs: README, `wiki/information/{overview,architecture,api,requirements,configuration,ai-tools}.md`,
  `wiki/environments/{env,setup}.md`, `.agents/wiki/{domain/membership-model,context/repository-map,sop/adding-a-platform}.md`,
  repository state.
* `.agents/rules/reflection-integration.md`, `module-boundaries.md`, `repository.md` and
  `build-and-test.md` still describe the MCIdentity binding; they are instruction files and
  are reported for review instead of edited.
* Next: task 3 cuts 2.0.0.

### Task 3, release/2.0.0

* Set `project-version=2.0.0` and added `wiki/logs/2/0/0/CHANGELOG.md`, listed in the
  logs index along with the missing 1.8.0 row.
* The chain merges in order #49 to #51; merging #51 runs Publish, then Release.
