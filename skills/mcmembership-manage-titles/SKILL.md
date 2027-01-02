---
name: mcmembership-manage-titles
description: Lets another plugin list, create, rename and delete the titles of MCMembership and read who holds one. Use it when your plugin brings its own titles, ranks or rewards that a membership is made of.
metadata:
  tags: agents/skill plugin/mcmembership
  updated: "2027-01-02"
---

# Manage the Titles of MCMembership

A membership is one title an account holds. Only an existing title can be given.

## When to Use

- Your plugin needs a title to exist before it gives it.
- Your plugin lists titles, or who holds one.

Not for giving or taking a title.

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

import java.util.concurrent.CompletableFuture;

import org.bukkit.Bukkit;

/** Makes sure a title exists. */
public final class Titles {

    /** @return true once the title exists, false without MCMembership */
    public CompletableFuture<Boolean> ensure(String name, String displayName) {
        MCMembershipProvider mcmembership = api();
        if (mcmembership == null) {
            return CompletableFuture.completedFuture(false);
        }
        return mcmembership.findTitle(name).thenCompose(found -> found.isPresent()
                ? CompletableFuture.completedFuture(true)
                : mcmembership.createTitle(name, displayName, null).thenApply(made -> true));
    }

    /** The API of MCMembership, or null on a server without it. Looked up at every call. */
    private static MCMembershipProvider api() {
        return Bukkit.getPluginManager().isPluginEnabled("MCMembership")
                ? Bukkit.getServicesManager().load(MCMembershipProvider.class) : null;
    }
}
```

2. Know the functions of `io.github.mcnaberius.mcmembership.common.MCMembershipProvider`. A title is
`io.github.mcnaberius.mcmembership.api.model.Title(String id, String name, String displayName, String texture, Instant createdAt)`.
`texture` is `null` for the default head.

| Function | Answers |
|---|---|
| `CompletableFuture<List<Title>> listTitles()` | Every title, by name |
| `List<String> knownTitleNames()` | The names of the last read, at once, for tab completion |
| `CompletableFuture<Optional<Title>> findTitle(String name)` | One title |
| `CompletableFuture<Title> createTitle(String name, String displayName, String texture)` | The new title |
| `CompletableFuture<Title> renameTitle(String name, String newName)` | The renamed title; holders keep it |
| `CompletableFuture<Title> setTitleDisplayName(String name, String displayName)` | The changed title |
| `CompletableFuture<Title> setTitleTexture(String name, String texture)` | The changed title |
| `CompletableFuture<Title> deleteTitle(String name)` | The deleted title; fails while somebody holds it |
| `CompletableFuture<List<Membership>> titleHolders(String name, int limit)` | Memberships of the title that have not ended |

3. A name is 1 to 50 of `a-z`, `0-9` and `_`. Keep `id`, not `name`, when you store a reference: a name can change.

4. A refusal, such as a taken name, fails the future with an `IllegalArgumentException` that says why.

## Threads

Every function may be called on any thread and none blocks. A future completes on a background thread, so go back
through a scheduler before you touch a player, a world or an inventory. Never call `join()` on a game thread.

## Without MCMembership

`ensure` answers `false`. Give no title then.

## Verification

1. Call `ensure("miner", "Miner")`. `/membership titles` shows `miner`.
2. Call it again. It answers `true` and makes no second title.
