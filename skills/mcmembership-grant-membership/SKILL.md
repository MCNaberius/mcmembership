---
name: mcmembership-grant-membership
description: Lets another plugin give a player, clan or guild a timed or permanent membership of MCMembership, or change when it expires. Use it for shops, rewards and achievements that hand out ranks or titles.
metadata:
  tags: agents/skill plugin/mcmembership
  updated: "2027-01-02"
---

# Grant a Membership of MCMembership

Gives an account a title, such as 30 days of `vip`. The title must exist; see the skill that manages titles.

## When to Use

- Your plugin sells or rewards a rank, subscription or title.
- Your plugin extends or shortens one.

Not for taking a membership away.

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
    compileOnly 'io.github.mcnaberius:mcmembership-api:5.2.0'
    compileOnly 'io.github.mcnaberius:mcmembership-common:5.2.0'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class. It is the only class of your plugin that names MCMembership types, so your plugin also loads on a server without MCMembership.

```java
package com.example.yourplugin;

import io.github.mcnaberius.mcmembership.common.MCMembershipProvider;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.bukkit.Bukkit;

/** Gives memberships. */
public final class MembershipGrants {

    /**
     * @param time how long from now, or null for permanent
     * @return true once stored, false without MCMembership
     */
    public CompletableFuture<Boolean> grant(UUID playerUuid, String type, Duration time) {
        MCMembershipProvider mcmembership = api();
        if (mcmembership == null || !mcmembership.accountsReady()) {
            return CompletableFuture.completedFuture(false);
        }
        Instant endedTime = time == null ? null : Instant.now().plus(time);
        return mcmembership.accountUuid(playerUuid).thenCompose(account -> account.isEmpty()
                ? CompletableFuture.completedFuture(false)
                : mcmembership.grantMembership(mcmembership.accountType(), account.get().toString(), type, endedTime)
                        .thenApply(saved -> true));
    }

    /** The API of MCMembership, or null on a server without it. Looked up at every call. */
    private static MCMembershipProvider api() {
        return Bukkit.getPluginManager().isPluginEnabled("MCMembership")
                ? Bukkit.getServicesManager().load(MCMembershipProvider.class) : null;
    }
}
```

2. Call it and handle failure. The future fails when no title has that name (`IllegalArgumentException`) or the database refuses the write. Do not tell the player they received the membership, and refund any price:

```java
new MembershipGrants().grant(player.getUniqueId(), "vip", Duration.ofDays(30))
        .whenComplete((stored, failure) -> { /* stored is true only when it is saved */ });
```

3. The function is `CompletableFuture<Membership> grantMembership(String accountType, String accountUuid, String type, Instant endedTime)` of `io.github.mcnaberius.mcmembership.common.MCMembershipProvider`. The future holds the saved `io.github.mcnaberius.mcmembership.api.model.Membership(String accountType, String accountUuid, String titleId, String type, Instant endedTime, Instant updatedAt)`.

A membership belongs to an account: a type and a UUID. For a player the type is `accountType()`, which is `player`, and the UUID is what `accountUuid(playerUuid)` answers. A clan or guild plugin uses its own type, such as `clan`, with the clan's UUID. `type` is the name of a title that exists. The UUID is passed as text and must be a real UUID.

4. A grant of a type the account already holds replaces the expiry. It does not add time. To extend, read the current `endedTime` first and pass the later instant. Read it with `getAccountMemberships(accountType, accountUuid)`, which answers a `CompletableFuture<List<Membership>>`.

5. Title names are matched without case.

## Threads

Every function may be called on any thread, a game thread included, and none blocks. A future that had to use the database completes on a background thread. A future answered from memory is already complete, so its callback runs on the thread that called. Before you touch a player, a world or an inventory in a callback, go back to the right thread: `player.getScheduler().run(plugin, task -> ..., null)` on Paper and Folia, `Bukkit.getScheduler().runTask(plugin, ...)` on Spigot. Never call `join()` on a game thread.

## Without MCMembership

`grant` answers `false`. Do not take payment then.

## Verification

1. Make the title with `/membership title create vip`, then call `grant` for an online player. The future answers `true`.
2. The player runs `/membership` and sees the type and its expiry.
3. Grant the same type with another duration. `/membership` shows the new expiry once, not two rows.
