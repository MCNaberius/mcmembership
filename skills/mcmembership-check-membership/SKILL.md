---
name: mcmembership-check-membership
description: Lets another plugin ask whether a player, clan or guild holds a membership of MCMembership, such as vip, and when it expires. Use it when your plugin gates a perk, rank or title on a membership.
metadata:
  tags: agents/skill plugin/mcmembership
  updated: "2027-01-02"
---

# Check a Membership of MCMembership

MCMembership keeps timed and permanent memberships (ranks, subscriptions, titles) for accounts. This skill reads them.

## When to Use

- Your plugin gives a perk only to holders of a membership.
- Your plugin lists what a player holds and until when.

Not for giving or taking a membership.

## Prerequisites

- Java 25, and a plugin for SpigotMC, PaperMC or Folia.
- MCLibs and MCMembership on the server.
- `plugin.yml` of your plugin:

```yaml
softdepend: [MCMembership]
```

  Use `depend: [MCMembership]` when your plugin is useless without it.

- `build.gradle` of your plugin. `GITHUB_ACTOR` and `GITHUB_TOKEN` hold a GitHub account and a token with `read:packages`.

```groovy
repositories {
    maven {
        url = 'https://maven.pkg.github.com/MCNaberius/mcmembership'
        credentials {
            username = System.getenv('GITHUB_ACTOR')
            password = System.getenv('GITHUB_TOKEN')
        }
    }
}

dependencies {
    compileOnly 'io.github.mcnaberius:mcmembership-api:5.1.1'
    compileOnly 'io.github.mcnaberius:mcmembership-common:5.1.1'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class. It is the only class of your plugin that names MCMembership types, so your plugin also loads on a server without MCMembership.

```java
package com.example.yourplugin;

import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.common.MCMembershipProvider;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.bukkit.Bukkit;

/** Reads memberships. */
public final class Memberships {

    /** @return whether the player holds an active membership of this type, false without MCMembership */
    public CompletableFuture<Boolean> has(UUID playerUuid, String type) {
        return of(playerUuid).thenApply(memberships ->
                memberships.stream().anyMatch(m -> m.type().equalsIgnoreCase(type)));
    }

    private CompletableFuture<List<Membership>> of(UUID playerUuid) {
        MCMembershipProvider mcmembership = api();
        if (mcmembership == null || !mcmembership.accountsReady()) {
            return CompletableFuture.completedFuture(List.of());
        }
        return mcmembership.accountUuid(playerUuid).thenCompose(account -> account.isEmpty()
                ? CompletableFuture.completedFuture(List.<Membership>of())
                : mcmembership.getAccountMemberships(mcmembership.accountType(), account.get().toString()));
    }

    /** The API of MCMembership, or null on a server without it. Looked up at every call. */
    private static MCMembershipProvider api() {
        return Bukkit.getPluginManager().isPluginEnabled("MCMembership")
                ? Bukkit.getServicesManager().load(MCMembershipProvider.class) : null;
    }
}
```

2. Read the result in a callback. A failed future means the database could not answer. Deny the perk then:

```java
new Memberships().has(player.getUniqueId(), "vip")
        .exceptionally(failure -> false)
        .thenAccept(vip -> { /* see Threads before you touch the player */ });
```

3. Know the functions. All are on `io.github.mcnaberius.mcmembership.common.MCMembershipProvider`:

| Function | Answers |
|---|---|
| `String accountType()` | The account type of players, `player` |
| `boolean accountsReady()` | Whether `accountUuid` can be answered now |
| `CompletableFuture<Optional<UUID>> accountUuid(UUID playerUuid)` | The account UUID of a player, empty when none or when `null` is passed |
| `CompletableFuture<List<Membership>> getAccountMemberships(String accountType, String accountUuid)` | The memberships that have not expired |
| `CompletableFuture<List<MembershipReceipt>> membershipHistory(String accountType, String accountUuid, String title, int limit)` | Each time the account got a title, the newest first: `receivedAt`, `endsAt`, `endedAt`, `endReason`, `givenBy`. `null` for the title means every title |
| `CompletableFuture<List<ReceiptCount>> membershipCounts(String accountType, String accountUuid, String title, int limit)` | How many `times` it got each title, with `firstAt` and `lastAt` |
| `void invalidateCache(String accountType, String accountUuid)` | Forgets the cached answer for one account |

A membership belongs to an account: a type and a UUID. For a player the type is `accountType()`, which is `player`, and the UUID is what `accountUuid(playerUuid)` answers. A clan or guild plugin uses its own type, such as `clan`, with the clan's UUID. `type` is the name of a title that exists. The UUID is passed as text and must be a real UUID.

4. `io.github.mcnaberius.mcmembership.api.model.Membership(String accountType, String accountUuid, String titleId, String type, Instant endedTime, Instant updatedAt)` is one row. `endedTime` is `null` for a membership that never expires. Compare types without case.

5. Answers are cached on each server. A grant made through this server's MCMembership is seen at once. A change from elsewhere, such as another server on the same database, is seen after 60 seconds at most. To see it now, call `invalidateCache(accountType, accountUuid)` and read again. A player's cache is dropped when they join and when they quit.

## Threads

Every function may be called on any thread, a game thread included, and none blocks. A future that had to use the database completes on a background thread. A future answered from memory is already complete, so its callback runs on the thread that called. Before you touch a player, a world or an inventory in a callback, go back to the right thread: `player.getScheduler().run(plugin, task -> ..., null)` on Paper and Folia, `Bukkit.getScheduler().runTask(plugin, ...)` on Spigot. Never call `join()` on a game thread.

## Without MCMembership

`has` answers `false`. Treat every player as holding nothing.

## Verification

1. Start the server with MCMembership and your plugin. `has` answers `false` for a new player.
2. Grant a membership to that player, then `has` answers `true`. `/membership` shows it in game.
3. Remove MCMembership. Your plugin starts with no error.
