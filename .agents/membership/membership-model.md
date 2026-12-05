---
name: The Membership Model
description: Account keys, membership types, expiry, the cache and asynchrony rules of mcmembership.
tags:
  - agents/domain
  - area/membership
related:
  - "[[repository-conventions]]"
  - "[[module-boundaries]]"
source-paths:
  - api/
  - common/
  - bukkit/
updated: 2026-12-05
---

# The Membership Model

Memberships are keyed by an account type and UUID pair, expire by `endedTime`, and are cached by `MCMembershipManager`.

## A membership is keyed by a pair

`(accountType, accountUuid)` identifies the **account**; adding the membership `type`
identifies the membership. The account type is a free-form string, so the namespace is open
by design: `AccountTypes.PLAYER` (`"player"`) is the type this plugin ships, and a clan plugin storing under `"clan"` keyed by the clan
UUID is an intended use, not an abuse.

Two rules follow, and neither is optional:

* **Never key anything by the account UUID alone.** Cache keys, queries, and API parameters
  carry the pair. Two account types may legitimately hold the same UUID.
* **Never enumerate account types.** No switch over known types, no validation that rejects
  an unknown one. Code that assumes `"player"` is the only type breaks every third-party
  consumer that stores its own types.

Every account is registered in the shared `accounts` table before its first membership is
written, and both membership tables reference it by foreign key. The shared columns are
`VARCHAR(50)` for the type and, on PostgreSQL, `UUID` for the identifier, so the database
refuses a longer type or, on PostgreSQL, a non-UUID identifier.

## Which account

**Every player's memberships belong to the player.** `MembershipAccountSource` in `api`
carries both halves of the key, and `AbstractMCMembershipPlugin.bindAccountSource()` binds
`MembershipAccountSource.players()` **once, at enable time**:

| Account type | Account UUID | Warmed / evicted on | Listener |
|---|---|---|---|
| `"player"` | The player UUID | Join / quit | `MCMembershipPlayerListener` |

MCIdentity 5.0.0 keeps one character per player UUID, wearing one profession at a time, so
the profession worn is not an account and a profession change leaves nothing in the cache to
clear. MCMembership does not read MCIdentity at all.

Callers read `accountType()` off the source they were handed rather than hard-coding
`"player"`. `MembershipCommand` interpolates it into its own messages rather than branching on
it.

## Membership types are also titles

A membership `type` is a free-form string too. `vip` and `mvp` are subscriptions;
`zombie_slayer` and `champion` are titles earned from an achievement, a quest, or a
ranking. The system does not distinguish them, and must not start to A title is a
membership whose head texture happens to differ. One account holds several types at once.

## Expiry

`endedTime` is an `Instant`, and **null means permanent**. An expired membership is not
deleted: `archiveMembership` moves it to the archive store and removes it from the active
one, so history survives. Anything that reports "active" filters by `endedTime`, and
`MCMembershipManager.pruneExpired()` drops expired entries from the cache on the schedule
set by `cache.prune_interval_minutes`.

## The cache

`MCMembershipManager` holds a `ConcurrentHashMap` of active memberships per account, with:

* `fetchAccountMemberships` — read through the cache, populating on a miss;
* `grantMembership` / `revokeMembership` — write through to the database and invalidate;
* `invalidateCache(accountType, accountUuid)` — one account; `clearCache()` — all;
* `pruneExpired()` — periodic eviction.

Anything that mutates membership state goes through the manager. Writing to an
`IMembershipDatabase` directly leaves the cache serving stale data to the GUI and to every
API consumer.

## Asynchrony

Every `IMembershipDatabase` method returns a `CompletableFuture` and none may run on the
server thread. Results that touch a player or an inventory are dispatched back through the
platform scheduler, which on Folia means the thread owning that player — the reason the
scheduler abstraction exists at all.

## The GUI is a view

`/membership` renders the sender's own player account's memberships, one custom head per type, sizing
the window to the page. It reads state and never becomes a second source of it. Facts for
humans: `wiki/information/configuration.md`
and `wiki/information/api.md`.
