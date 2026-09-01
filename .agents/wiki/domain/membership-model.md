---
name: agent-wiki-domain-membership-model
description: How a membership is identified, granted, expired and cached — the open account-type namespace and the rules that follow from it.
---

# Domain — The Membership Model

## A membership is keyed by a pair

`(accountType, accountUuid)` identifies the **account**; adding the membership `type`
identifies the membership. The account type is a free-form string, so the namespace is open
by design: `AccountTypes.IDENTITY` (`"identity"`) and `AccountTypes.PLAYER` (`"player"`) are
the two types this plugin ships, and a clan plugin storing under `"clan"` keyed by the clan
UUID is an intended use, not an abuse.

Two rules follow, and neither is optional:

* **Never key anything by the account UUID alone.** Cache keys, queries, and API parameters
  carry the pair. Two account types may legitimately hold the same UUID.
* **Never enumerate account types.** No switch over known types, no validation that rejects
  an unknown one. Code that assumes `"identity"` is the only type breaks every third-party
  consumer — and, since MCIdentity became optional, breaks the plugin's own player binding
  too.

## Which account — identity or player

**MCIdentity is optional, and its presence is what picks the binding.**
`MembershipAccountSource` in `api` carries both halves of the key, and
`AbstractMCMembershipPlugin.bindAccountSource()` chooses one implementation of it **once, at
enable time**:

| MCIdentity | Account type | Account UUID | Warmed / evicted on | Listener |
|---|---|---|---|---|
| Installed | `"identity"` | The identity UUID | Equip / unequip | `MCMembershipIdentityListener`, over the reflective bridge |
| Absent, or unbindable | `"player"` | The player UUID | Join / quit | `MCMembershipPlayerListener` |

Under the identity binding the account UUID is the **MCIdentity identity UUID**, never the
base player UUID: one player switching identities is a different account with different
memberships, and falling back to the player there would show one identity another's records.
That is why `MembershipAccountSource.identities(...)` completes **empty** when no identity is
equipped rather than substituting the player.

Three things follow:

* **Exactly one listener is ever registered**, so a server never holds one player under both
  account types.
* **The choice is never re-tested downstream.** Callers read `accountType()` off the source
  they were handed. `MembershipCommand` interpolates it into its own messages rather than
  branching on it.
* **Installing or removing MCIdentity switches the binding on the next start.** Records under
  the other type stay in the database and stop being read; nothing migrates them.

The reflective binding itself is
[`../../rules/reflection-integration.md`](../../rules/reflection-integration.md).

## Membership types are also titles

A membership `type` is a free-form string too. `vip` and `mvp` are subscriptions;
`zombie_slayer` and `champion` are titles earned from an achievement, a quest, or a
ranking. The system does not distinguish them, and must not start to — a title is a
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

`/membership` renders the sender's own account's memberships — their active identity, or
their player account where MCIdentity is absent — one custom head per type, sizing
the window to the page. It reads state and never becomes a second source of it. Facts for
humans: [`../../../wiki/information/configuration.md`](../../../wiki/information/configuration.md)
and [`../../../wiki/information/api.md`](../../../wiki/information/api.md).
