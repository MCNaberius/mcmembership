---
name: mcmembership-revoke-membership
description: Lets another plugin take a membership of MCMembership away from a player, clan or guild before it expires. Use it for refunds, punishments and disbanded clans.
metadata:
  tags: agents/skill plugin/mcmembership
  updated: "2026-12-24"
---

# Revoke a Membership of MCMembership

Removes a membership from an account. MCMembership keeps a copy in its archive.

## When to Use

- Your plugin ends a rank or title early.

Not needed when a membership runs out: it expires by itself.

## Prerequisites

- Java 25, and a plugin for SpigotMC, PaperMC or Folia.
- MCLibs and MCMembership on the server. MCMembership is off until `enable: true` is set in `plugins/MCMembership/config.yml`.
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
    compileOnly 'io.github.mcnaberius:mcmembership-api:4.2.1'
    compileOnly 'io.github.mcnaberius:mcmembership-common:4.2.1'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class. It is the only class of your plugin that names MCMembership types, so your plugin also loads on a server without MCMembership.

```java
package com.example.yourplugin;

import io.github.mcnaberius.mcmembership.common.MCMembershipProvider;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.bukkit.Bukkit;

/** Takes memberships away. */
public final class MembershipRevokes {

    /** @return true once archived, false without MCMembership */
    public CompletableFuture<Boolean> revoke(UUID playerUuid, String type) {
        MCMembershipProvider mcmembership = api();
        if (mcmembership == null || !mcmembership.accountsReady()) {
            return CompletableFuture.completedFuture(false);
        }
        return mcmembership.accountUuid(playerUuid).thenCompose(account -> account.isEmpty()
                ? CompletableFuture.completedFuture(false)
                : mcmembership.revokeMembership(mcmembership.accountType(), account.get().toString(), type)
                        .thenApply(done -> true));
    }

    /** The API of MCMembership, or null on a server without it. Looked up at every call. */
    private static MCMembershipProvider api() {
        return Bukkit.getPluginManager().isPluginEnabled("MCMembership")
                ? Bukkit.getServicesManager().load(MCMembershipProvider.class) : null;
    }
}
```

2. Call it and handle failure. The future fails when the database refuses the write, and the membership may still be there:

```java
new MembershipRevokes().revoke(player.getUniqueId(), "vip")
        .whenComplete((archived, failure) -> { /* log a failure and try again later */ });
```

3. The function is `CompletableFuture<Void> revokeMembership(String accountType, String accountUuid, String type)` of `io.github.mcnaberius.mcmembership.common.MCMembershipProvider`.

A membership belongs to an account: a type and a UUID. For a player the type is `accountType()`, which is `player`, and the UUID is what `accountUuid(playerUuid)` answers. A clan or guild plugin uses its own type, such as `clan`, with the clan's UUID. A type is lower-case snake_case of at most 50 characters. The UUID is passed as text and must be a real UUID.

4. Pass the type exactly as it was granted. The future does not say whether the account held it. When that matters, read first with `CompletableFuture<List<Membership>> getAccountMemberships(String accountType, String accountUuid)`.

## Threads

Every function may be called on any thread, a game thread included, and none blocks. A future that had to use the database completes on a background thread. A future answered from memory is already complete, so its callback runs on the thread that called. Before you touch a player, a world or an inventory in a callback, go back to the right thread: `player.getScheduler().run(plugin, task -> ..., null)` on Paper and Folia, `Bukkit.getScheduler().runTask(plugin, ...)` on Spigot. Never call `join()` on a game thread.

## Without MCMembership

`revoke` answers `false`. Keep the request and apply it when MCMembership is back.

## Verification

1. Grant `vip` to a player, then call `revoke`. The future answers `true`.
2. The player runs `/membership`. The `vip` entry is gone.
