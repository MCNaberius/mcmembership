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
updated: 2027-01-02
---

# The Membership Model

Memberships are keyed by an account type and UUID pair, expire by `endedTime`, and are cached by `MembershipCache`.

## A membership is keyed by a pair

`(accountType, accountUuid)` identifies the **account**; adding the `titleId`
identifies the membership. The account type is a free-form string, so the namespace is open
by design: the MCLibs constant `AccountTypes.PLAYER` (`"player"`) is the type this plugin ships, and a clan plugin storing under `"clan"` keyed by the clan
UUID is an intended use, not an abuse.

Two rules follow, and neither is optional:

* **Never key anything by the account UUID alone.** Cache keys, queries, and API parameters
  carry the pair. Two account types may legitimately hold the same UUID.
* **Never enumerate account types.** No switch over known types, no validation that rejects
  an unknown one. Code that assumes `"player"` is the only type breaks every third-party
  consumer that stores its own types.

Every account is registered in the shared `accounts` table before its first membership is
written, and both membership tables reference it by foreign key. The MCLibs
`SharedAccounts` creates that table, so no plugin carries its layout. The SQL backends turn
the key into an MCLibs `Account`, which refuses an identifier that is not a UUID and a type
that is not lower-case snake_case of at most 50 characters.

## Which account

**Every player's memberships belong to the player.** `MembershipAccountSource` in `api`
carries both halves of the key, and `MCMembershipLifecycle` binds
`MembershipAccountSource.players()` **once, at enable time**:

| Account type | Account UUID | Warmed / evicted on | Listener |
|---|---|---|---|
| `"player"` | The player UUID | Join / quit | `MCMembershipPlayerListener` |

MCIdentity 5.0.0 keeps one character per player UUID, wearing one profession at a time, so
the profession worn is not an account and a profession change leaves nothing in the cache to
clear. MCMembership does not read MCIdentity at all.

Callers read `accountType()` and `accountUuid()` from `MCMembershipProvider` rather than
hard-coding `"player"`. `MembershipCommand` interpolates it into its own messages rather than branching on
it.

## Titles

A title is a row of `membership_titles` (`Title`): a stable `id`, a unique snake_case `name` that may be renamed, a
display name, a texture and a creation time. A membership row holds the `title_id`; reads join the name as
`Membership.type`. Nothing is seeded and no setting makes a title. `Titles` holds the rules: only an existing title is
given, and a held title is not deleted.

## Expiry

`endedTime` is an `Instant`, and **null means permanent**. `MembershipChanges.expire`, run with the cache prune, moves
ended rows out (`expireMemberships`), which logs `membership.expired` once even with several servers. Until
then anything that reports "active" filters by `endedTime`, a cached read included. Time columns hold UTC in every
backend, and a value that is present but unreadable fails the read: null would make a timed membership permanent.

## History

`membership_history` has one row for each time an account got a title, written in the transaction that gives it
(`ReceiptTable`, `ReceiptCollection`). Nothing deletes a row. `ended_at` is null while it is held; `end_reason` is
`expired` (at its own end), `revoked` or `replaced`. `MembershipChanges.grant` reads who gives it from `LogContext` before
the first thread change. Names are read from the title while it exists, else from the row.

## The cache

`MembershipCache` holds the last read per account for at most 60 seconds, so a change of another server shows after that. It keeps the future of the read, so a read overtaken by an invalidation or a failed read is not used again. A join invalidates before it reads. `MCMembershipProvider` calls it and `MembershipChanges`:

* `getAccountMemberships` (`MembershipCache.get`): read through, populate on a miss;
* `grantMembership` / `revokeMembership` (`MembershipChanges`): write to the database, then invalidate;
* `invalidateCache(accountType, accountUuid)`: one account;
* renaming, changing or deleting a title clears the cache, because memberships carry the name;
* `MembershipCache.prune()`: removes old answers every `cache.prune_interval_minutes`, called by the plugin only.
* `MembershipChanges.finish()`: waits for the writes under way. The plugin calls it before it closes the database, for at most 10 seconds.

Anything that mutates membership state goes through the provider. Writing to an
`IMembershipDatabase` directly leaves the cache serving stale data to the GUI and to every
API consumer.

## Asynchrony

Every `IMembershipDatabase` method returns a `CompletableFuture` and none may run on the
server thread. Results that touch a player or an inventory are dispatched back through the
platform scheduler, which on Folia means the thread owning that player — the reason the
scheduler abstraction exists at all.

## The GUI is a view

`/membership` renders the sender's own player account's memberships, one custom head per title, sizing
the window to the page. It reads state and never becomes a second source of it. Facts for
humans: `wiki/information/configuration.md`
and `wiki/information/api.md`.
