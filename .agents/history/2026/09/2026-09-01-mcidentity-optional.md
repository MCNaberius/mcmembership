---
name: 2026-09-01 MCIdentity Becomes Optional
description: Record of making MCIdentity an optional dependency, identity binding when it is installed, player binding when it is not, and the platform API bump that shipped with it.
tags:
  - agents/history
  - area/bukkit
date: 2026-09-01
---

# 2026-09-01 MCIdentity Becomes Optional

*Opened on project version 1.1.0. The version is unchanged by this work.*

## Goal

MCMembership must run on a server that does not have MCIdentity installed. Today
MCIdentity is a hard dependency: every `plugin.yml` declares `depend: [MCIdentity]`, so a
server without it refuses to load the plugin at all, and every membership is keyed to an
identity UUID with no other binding available.

## Objective

* With MCIdentity installed, nothing changes: memberships key to the active identity UUID
  under account type `identity`.
* Without MCIdentity, the plugin enables normally and memberships key to the player UUID
  under account type `player`.
* The three server APIs move to the latest versions published by their own repositories.
* `./gradlew build` passes, compilation and tests.

## Detail and constraints

* **MCIdentity stays off every compile classpath.** It is still reached only through the
  reflective `MCIdentityBridge`; no artifact is added, and the build still needs no
  credentials.
* **The degrade-to-empty contract holds.** An installed but incompatible MCIdentity logs
  once and falls back to the player binding rather than failing to enable.
* **Account types are never enumerated.** No switch over known types and no validation
  that rejects an unknown one — the account type is selected once, at bind time, and
  carried as data everywhere else.
* **`project-version` is not bumped.** No version claim, and no new `wiki/logs/` directory.
* `.agents/rules/` is gated by the discovery protocol, so a rule made stale by this work is
  reported as a finding rather than edited.

## Decisions

* **A new `api` contract, `MembershipAccountSource`, rather than a second identity path.**
  It answers "which account do this player's memberships belong to?" as an account type
  plus an account UUID. `IdentitySource` keeps its single responsibility — reading the
  active identity — and the two bindings become two factories on the new contract instead
  of a branch at every call site.
* **Account selection happens once, at enable time.** `AbstractMCMembershipPlugin` picks
  the source and everything downstream reads `accountType()` off it, which is what keeps
  the "never enumerate account types" rule intact.
* **`softdepend`, not a removed `depend`.** MCIdentity is still loaded before MCMembership
  when it is present, which the reflective bridge relies on; it is simply no longer
  required to be present.
* **Player mode gets the same cache lifecycle as identity mode.** Join warms the cache,
  quit evicts it, mirroring equip/unequip — otherwise player mode would be the only
  binding with a cold cache.
* **Folia moves to a beta.** `26.2.build.7-beta` is the latest `folia-api` published; there
  is no 26.2 stable yet. Spigot and Paper both have 26.2 lines.

## Task list

| # | Title | Scope | Branch | Base | Files / areas | PR |
|---|---|---|---|---|---|---|
| 1 | Task record | This file — the plan, before the work | `chore/mcidentity-optional-plan` | `master` | `.agents/memory/tasks/`, `.agents/index/memory-index.md` | #19 |
| 2 | Platform API bump | Latest spigot, paper and folia APIs | `build/platform-api` | 1 | `bukkit/build.gradle`, `platforms/*/build.gradle` | #20 |
| 3 | The account contract | `AccountTypes.PLAYER` and `MembershipAccountSource` | `feat/account-source` | 2 | `api/` | #21 |
| 4 | The optional binding | Source selection, player listener, command wiring, `softdepend` | `feat/account-binding` | 3 | `bukkit/`, `platforms/*/plugin.yml`, tests | #22 |
| 5 | Documentation | Both wiki trees brought in line with the code | `docs/mcidentity-optional` | 4 | `README.md`, `wiki/`, `.agents/wiki/` | #23 |
| 6 | Release | Memory state, index rows, the closing entry | `chore/mcidentity-optional-release` | 5 | `.agents/memory/`, `.agents/index/` | #24 |

Task 1 branches from `master` and task `k` from task `k-1`, so every branch already contains
everything before it and the merges stay conflict-free — `{shared}/planning/task-workflow.md`
§C. One pull request per branch, opened only on explicit approval; no version bump, so there
is no `wiki/logs/` entry and `project-version` stays `1.1.0`.

## Progress

### Task 1 — the record

Wrote this file: goal, objective, constraints, the decisions above, and the task list, all
before any source change exists. Registered it in
[`../../index/memory-index.md`](../../index/memory-index.md) in the same commit.

Nothing else landed. The next task is the platform API bump, which is independent of the
binding work and is done first so the rest is written and tested against the API line the
plugin will actually ship on.

### Task 2 — the platform API bump

Read the latest version from each server's own repository and moved every declaration onto
it:

| API | Was | Now | Source |
|---|---|---|---|
| `org.spigotmc:spigot-api` | `26.1.2-R0.1-SNAPSHOT` | `26.2-R0.1-SNAPSHOT` | `hub.spigotmc.org` snapshots, `<latest>` |
| `io.papermc.paper:paper-api` | `26.1.2.build.+` | `26.2.build.+` | `repo.papermc.io`, latest `26.2.build.121-stable` |
| `dev.folia:folia-api` | `26.1.2.build.8-stable` | `26.2.build.7-beta` | `repo.papermc.io`, `<release>` |

Each module keeps the version style it already used — Paper stays on a dynamic `.+` so it
tracks the newest build of the line, Spigot and Folia stay pinned. **Folia's latest is a
beta**: there is no `26.2` stable build published, so the newest API available on that line
is `26.2.build.7-beta`. Both declarations carry a comment saying so, since a pinned beta
otherwise reads as an accident.

Nothing in the source needed changing for the bump — the full build passes on the new line.

### Task 3 — the account contract

Added `AccountTypes.PLAYER` (`"player"`) beside the existing `IDENTITY`, and
`io.github.mcnaberius.api.account.MembershipAccountSource` — the contract that answers
"which account do this player's memberships belong to?" as an account type plus an account
UUID, with two static factories: `players()` and `identities(IdentitySource)`.

Why a new contract rather than a branch at each call site: `IdentitySource` keeps its one
job, reading the active identity, and the difference between the two bindings collapses to
which factory the bootstrap calls. Callers read `accountType()` off the source they were
handed, so nothing downstream tests for MCIdentity or switches over known types — the rule
in `.agents/wiki/domain/membership-model.md` stays intact by construction, and a
third-party consumer supplying its own source travels the same path.

`players()` is deliberately always ready and always resolving, which is what makes it usable
as the fallback when an installed MCIdentity cannot be bound: it can never itself be the
thing that fails. `identities(...)` deliberately does **not** fall back to the player when
no identity is equipped — that would show one identity another's memberships.

The `api` module had no test source set; it has one now (JUnit 5, matching every other
module) and nine tests covering both bindings. Publication is unaffected.

### Task 4 — the optional binding

`depend: [MCIdentity]` became `softdepend: [MCIdentity]` in all four `plugin.yml` files.
That is the change that actually makes MCIdentity optional: a hard `depend` stops the server
loading the plugin at all before any code runs, while `softdepend` still guarantees
MCIdentity loads first when it is installed.

`AbstractMCMembershipPlugin.bindAccountSource()` now decides the binding once, at enable
time, and registers the cache listener that binding needs:

* MCIdentity resolved → `MembershipAccountSource.identities(bridge)`, with
  `MCMembershipIdentityListener` subscribed over the reflective bridge (warm on equip, evict
  on unequip). Logged at INFO.
* MCIdentity absent, or installed but unbindable → `MembershipAccountSource.players()`, with
  the new `MCMembershipPlayerListener` registered (warm on join, evict on quit). The absent
  case is logged at INFO by the bootstrap; the unbindable case is already logged at SEVERE by
  `MCIdentityBridge.resolve`, so it is not logged twice.

`MCIdentityBridge.resolve` no longer logs when the core plugin is simply absent — that was a
`severe` claiming a problem where there is only a server that does not run MCIdentity. The
incompatible-core message now names the player fallback instead of saying memberships will
not resolve.

The `bukkit/build.gradle` comment describing MCIdentity as "a hard runtime dependency
(`depend: [MCIdentity]`)" is corrected in the same commit — it is the file this change makes
false, so leaving it for the documentation task would ship a self-contradicting build script.

`MembershipCommand` takes a `MembershipAccountSource` in place of an `IdentitySource` and
interpolates `accountType()` into its messages, so "You have no active identity" on an
MCIdentity server and the player wording elsewhere come from one code path with no branch on
the type.

Tests: `MembershipCacheListenerTest` in `bukkit` asserts the two listeners key to different
account types, that the player listener is a Bukkit `Listener` handling join and quit at
MONITOR, and that the identity listener stays free of Bukkit events. All four platform
structure tests now assert that **every** `plugin.yml` on the classpath declares
`softdepend: [MCIdentity]` and no hard `depend:` — the engine's scan covers the three
bundled platform descriptors as well as its own, which is what a regression here would break.

`AbstractMCMembershipPlugin.getAccountSource()` exposes the chosen binding beside
`getManager()` and `getProvider()`. Without it a third-party plugin storing its own
memberships would have to hard-code an account type and would be wrong on half the servers —
and the API guide could not give correct advice, since its standing "never key by the player
UUID" warning is now the right thing to do where MCIdentity is absent.

Verified: `./gradlew build` green, 32 tests across 9 classes, 0 failures. The shaded
`MCMembership-1.1.0.jar` carries exactly one `plugin.yml`, and it declares `softdepend`.

### Task 5 — the documentation

Both wiki trees brought in line with the code:

* `README.md`, `wiki/information/overview.md` — MCIdentity described as optional, both
  bindings named, the API line corrected to `26.2.x`.
* `wiki/information/architecture.md` — a new **The account binding** section with the
  two-row table and where the decision is made, and the MCIdentity section rewritten around
  `softdepend` and the fallback.
* `wiki/information/requirements.md`, `wiki/environments/setup.md` — MCIdentity moved from a
  runtime requirement to an optional one; the install steps no longer start with it.
* `wiki/information/configuration.md` — a note that the binding is detected, not configured:
  there is no `config.yml` key for it.
* `wiki/information/api.md` — the largest edit. Section 4 previously said *never* key by the
  player UUID and showed `grantMembership("player", …)` as the wrong answer; that is now the
  **right** answer on a server without MCIdentity. It is reframed as "match the server's
  account binding", with the correct-on-both snippet reading the type off
  `getAccountSource()`, the old warning kept but scoped to MCIdentity servers, and a fourth
  rule saying the two account types never merge. Section 3 gained the join/quit path and how
  to support both bindings from one jar.
* `.agents/wiki/context/repository-map.md`, `.agents/wiki/domain/membership-model.md` — the
  new `api` package, the second listener, the binding table, and the reason
  `identities(...)` must not fall back to the player.

`.agents/rules/reflection-integration.md` said `depend: [MCIdentity]` guarantees load order
and called MCIdentity a hard dependency. Instruction files are gated by
`{shared}/rules/discovery-protocol.md`, so it was **reported as a finding** and not touched
until the user selected it; it is applied here. The rule now states that `softdepend`
guarantees load order only when MCIdentity is installed, that its absence selects the player
binding rather than being a failure, and that a hard `depend` must never be restored — with
a pointer to the four structure tests that enforce it.

### Task 6 — the release

No version bump and no `wiki/logs/` entry: `project-version` stays `1.1.0`, and a version
directory is a version claim needing explicit approval.

* `.agents/memory/state/repository-state.md` — stack, test count, the 26.2 API line, the
  optional binding, and a next step naming the six-branch stack.
* `.agents/memory/decisions/branch-convention-recovery.md` — new. The auto-activation
  diagnostic: this work first landed on `claude/dazzling-heisenberg-ad40tl`, because a
  harness-injected branch assignment was mis-read as a precedence-1 user instruction when
  `{shared}/rules/auto-activation.md` ranks tool-injected defaults *below* rules. Recorded
  rather than left in the session, since the next session starts by reading memory and this
  is a failure an agent will meet again.
* `.agents/index/memory-index.md` — a new **Decisions** section carrying that row.
* This record closed out below.

The repository's configuration was deliberately left alone. `AGENTS.md` mirrors the shared
trigger table correctly and activation succeeded; it did not cause the failure. The real gap
belongs to the shared set and is raised as a `shared` discovery finding.

## State

**Done**, as a six-branch stack off `master` (`82c5786`), opened as #19 → #24: `chore/mcidentity-optional-plan` →
`build/platform-api` → `feat/account-source` → `feat/account-binding` →
`docs/mcidentity-optional` → `chore/mcidentity-optional-release`. The tool-named branch this
work first landed on is deleted, locally and on the remote.

Verified: `./gradlew clean build` green, 32 tests across 9 classes, 0 failures; the shaded
`MCMembership-1.1.0.jar` carries one `plugin.yml` and it declares `softdepend`.

Not verified: either binding on a live server — no test can equip an identity or join a
server. Not done: no pull requests (§F gates those on an explicit yes) and no version bump.
