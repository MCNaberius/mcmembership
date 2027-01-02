# Developer API Usage

[← Back to README](../../README.md)

This guide explains how to integrate a **new custom plugin** (for example a shop,
perk, or rank system) with **MCMembership**. The membership system is exposed
through the pure‑Java `api`/`common` modules, published to GitHub Packages.

> **Memberships belong to the player account.** Every player's memberships bind to
> account type `"player"`, keyed by the player UUID.
> [MCIdentity](https://github.com/MCOriax/mcidentity) keeps one character per player
> wearing one profession at a time, so the profession worn never changes the account.
> Read the account type off the plugin rather than hard-coding it — see
> [section 4](#4-architecture-warning--match-the-servers-account-binding) before
> writing any membership call.

**Contents**

1. [Dependency Import](#1-dependency-import)
2. [API Usage](#2-api-usage)
3. [Bukkit Integration](#3-bukkit-integration)
4. [Architecture Warning — match the server's account binding](#4-architecture-warning--match-the-servers-account-binding)
5. [Custom account types — clan, guild, and beyond](#5-custom-account-types--clan-guild-and-beyond)

---

## 1. Dependency Import

MCMembership's library modules are published to the **GitHub Packages** Maven
registry for the repository `MCNaberius/mcmembership`. GitHub Packages **always
requires authentication**, even to read public packages, so consumers must
supply a GitHub username and a Personal Access Token (classic) that has the
`read:packages` scope.

### 1.1 Configure the repository and credentials

Never hard‑code credentials in `build.gradle`. Read them from environment
variables or from your **`~/.gradle/gradle.properties`** (outside the project):

```properties
# ~/.gradle/gradle.properties
gpr.user=your-github-username
gpr.key=ghp_your_personal_access_token_with_read_packages
```

```groovy
// build.gradle
repositories {
    mavenCentral()

    maven {
        name = "MCMembershipGitHubPackages"
        url = uri("https://maven.pkg.github.com/MCNaberius/mcmembership")
        credentials {
            // Falls back to the GITHUB_ACTOR / GITHUB_TOKEN env vars in CI.
            username = project.findProperty("gpr.user") ?: System.getenv("GITHUB_ACTOR")
            password = project.findProperty("gpr.key")  ?: System.getenv("GITHUB_TOKEN")
        }
    }
}
```

### 1.2 Declare the dependencies (`compileOnly`, version `5.1.0`)

MCMembership is present on the server at runtime, so you compile against it but
do **not** bundle/shade it — use the `compileOnly` configuration. The published
coordinates are group `io.github.mcnaberius`, version `4.0.0`:

```groovy
// build.gradle
dependencies {
    // MCMembership — provided by the server at runtime, so compileOnly only.
    compileOnly 'io.github.mcnaberius:mcmembership-api:5.1.0'      // interfaces & models
    compileOnly 'io.github.mcnaberius:mcmembership-common:5.1.0'   // MCMembershipProvider + data layer

    // MCLibs — the AccountTypes constants. Its packages are in MCEngine/mclibs.
    compileOnly 'io.github.mcengine:mclibs-api:0.9.0'

    // Your own server platform API (example)
    compileOnly 'org.spigotmc:spigot-api:26.4-R0.1-SNAPSHOT'
}
```

> The jar file names are `mcmembership-api-4.0.0.jar`,
> and `mcmembership-common-4.0.0.jar` (set
> via `archivesName`), and from 1.7.0 the **Maven artifactIds** match them:
> `mcmembership-api`, `mcmembership-common`, and `mcmembership-bukkit` (the plugin
> itself, which an integration does not need). Releases
> before 1.7.0 published them under the bare `api`, `common`, and `bukkit`.

### 1.3 Load order

So MCMembership initializes before your plugin, declare it as a dependency in
your own `plugin.yml`:

```yaml
name: MyRankPlugin
main: com.example.rank.RankPlugin
version: 1.0.0
api-version: '1.20'
depend: [MCMembership]        # use softdepend if MCMembership is optional
```

---

## 2. API Usage

The whole API is one class,
`io.github.mcnaberius.mcmembership.common.MCMembershipProvider`. MCMembership registers
it with Bukkit's `ServicesManager` when it enables, the same way on SpigotMC, PaperMC and
Folia:

```java
import io.github.mcnaberius.mcmembership.common.MCMembershipProvider;
import org.bukkit.Bukkit;

MCMembershipProvider provider = Bukkit.getServicesManager().load(MCMembershipProvider.class);
if (provider == null) {
    // MCMembership is disabled, or its database failed to come up.
    return;
}
```

> **Threading.** Database operations return a `CompletableFuture<…>` and complete
> on a background thread; an answer from the cache is already complete. Hop back
> to the server thread (Bukkit scheduler, or the region/global scheduler on Folia)
> before calling any thread‑confined Bukkit API such as inventories or entities.

The membership account is identified by an **account type** and an **account
UUID**. For a player that pair is:

| Account type | Account UUID |
| --- | --- |
| `AccountTypes.PLAYER` (`"player"`) | The **player UUID** |

The constant lives in `io.github.mcengine.mclibs.api.account.AccountTypes`, in the MCLibs `mclibs-api` library. Rather than
hard-coding it, ask the provider:

```java
String accountType = provider.accountType();          // "player"
provider.accountUuid(player.getUniqueId())            // CompletableFuture<Optional<UUID>>
        .thenAccept(opt -> opt.ifPresent(accountUuid -> {
            // every membership call for this player uses this pair
        }));
```

The examples in 2.1–2.4 below use `AccountTypes.PLAYER` and the player UUID. See
[section 4](#4-architecture-warning--match-the-servers-account-binding).

The account type is free-form, so any other plugin can bind memberships to its
own entities by choosing its own type — see
[section 5](#5-custom-account-types--clan-guild-and-beyond).

### 2.1 Check — is a membership active?

```java
import io.github.mcengine.mclibs.api.account.AccountTypes;
import java.util.UUID;

UUID playerUuid = player.getUniqueId();

provider.getAccountMemberships(AccountTypes.PLAYER, playerUuid.toString())
        .thenAccept(memberships -> {
            if (memberships.stream().anyMatch(m -> m.type().equalsIgnoreCase("vip"))) {
                // grant the VIP perk for this player
            }
        });
```

### 2.2 Fetch — list an account's active memberships

`getAccountMemberships` returns only the currently active (non‑expired)
memberships and keeps the result for up to 60 seconds:

```java
import io.github.mcnaberius.mcmembership.api.model.Membership;
import java.util.List;

provider.getAccountMemberships(AccountTypes.PLAYER, playerUuid.toString())
        .thenAccept(memberships -> {
            for (Membership m : memberships) {
                String type = m.type();          // e.g. "vip"
                var endedTime = m.endedTime();    // null == permanent
            }
        });
```

The `Membership` record carries `accountType`, `accountUuid`, `titleId`, `type` (the name of the title),
`endedTime` (nullable — `null` means the membership never expires), and
`updatedAt`.

### 2.3 Grant / extend — persist a membership

`grantMembership` gives an **existing** title and invalidates the cache; it fails with an `IllegalArgumentException` when
no title has that name. Make one with `createTitle(name, displayName, texture)`, and read them with `listTitles()`. Pass
`null` for the expiry to make it permanent:

```java
import java.time.Instant;
import java.time.temporal.ChronoUnit;

// 30-day VIP for this player:
Instant expiresAt = Instant.now().plus(30, ChronoUnit.DAYS);
provider.grantMembership(AccountTypes.PLAYER, playerUuid.toString(), "vip", expiresAt)
        .thenAccept(saved -> { /* saved is the persisted Membership */ });

// Permanent membership (never expires):
provider.grantMembership(AccountTypes.PLAYER, playerUuid.toString(), "founder", null);
```

### 2.4 Revoke a membership

`revokeMembership` takes the membership away, writes its end to the history and invalidates the
cache:

```java
provider.revokeMembership(AccountTypes.PLAYER, playerUuid.toString(), "vip")
        .thenAccept(revoked -> { /* false when the account did not hold it */ });
```

<details>
<summary><strong>Full <code>MCMembershipProvider</code> method reference</strong></summary>

<details>
<summary><code>getAccountMemberships(String accountType, String accountUuid)</code></summary>

- **Description**: Retrieves all currently active memberships for an account (cached).
- **Parameters**:
    - `accountType`: The account type.
    - `accountUuid`: The account UUID.
- **Return Type**: `CompletableFuture<List<Membership>>`
</details>

<details>
<summary><code>grantMembership(String accountType, String accountUuid, String type, Instant endedTime)</code></summary>

- **Description**: Grants or extends a membership and invalidates the cache.
- **Parameters**:
    - `accountType`: The account type.
    - `accountUuid`: The account UUID.
    - `type`: The membership type.
    - `endedTime`: The expiration instant, or `null` for a permanent membership.
- **Return Type**: `CompletableFuture<Membership>`
</details>

<details>
<summary><code>revokeMembership(String accountType, String accountUuid, String type)</code></summary>

- **Description**: Revokes an active membership, writes its end to the history, and invalidates the cache.
- **Parameters**:
    - `accountType`: The account type.
    - `accountUuid`: The account UUID.
    - `type`: The membership type.
- **Return Type**: `CompletableFuture<Boolean>`, `false` when the account did not hold it
</details>

<details>
<summary><code>membershipHistory(String accountType, String accountUuid, String title, int limit)</code>, <code>membershipCounts</code></summary>

- **Description**: Each time an account got a title, the newest first, or how many times with the first and the last
  one. `null` for the account or the title means every one.
- **Return Type**: `CompletableFuture<List<MembershipReceipt>>` and `CompletableFuture<List<ReceiptCount>>`
</details>

<details>
<summary><code>listTitles()</code>, <code>findTitle</code>, <code>createTitle</code>, <code>renameTitle</code>, <code>setTitleDisplayName</code>, <code>setTitleTexture</code>, <code>deleteTitle</code>, <code>titleHolders</code></summary>

- **Description**: Reads and changes the titles. A refusal, such as a taken name or a title somebody holds, fails the
  future with an `IllegalArgumentException` that says why. `knownTitleNames()` answers the names of the last read at once.
- **Return Type**: futures of `List<Title>`, `Optional<Title>`, `Title` and `List<Membership>`
</details>

<details>
<summary><code>invalidateCache(String accountType, String accountUuid)</code></summary>

- **Description**: Forgets the cached memberships of one account, so the next read asks the database.
- **Return Type**: `void`
</details>

<details>
<summary><code>accountType()</code>, <code>accountsReady()</code>, <code>accountUuid(UUID playerUuid)</code></summary>

- **Description**: Which account a player's memberships belong to.
- **Return Type**: `String`, `boolean`, `CompletableFuture<Optional<UUID>>`
</details>

</details>

---

## 3. Bukkit Integration

MCMembership keeps its own cache warm on Bukkit's `PlayerJoinEvent` and
`PlayerQuitEvent`. Build your own perk/rank plugin on the same transitions, so you
load and unload your data at the moments the account becomes (in)active. A
profession change in MCIdentity keeps the same player, so it needs no handling.

```java
package com.example.rank;

import io.github.mcengine.mclibs.api.account.AccountTypes;
import io.github.mcnaberius.mcmembership.common.MCMembershipProvider;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public class RankListener implements Listener {

    private final MCMembershipProvider provider;

    public RankListener(MCMembershipProvider provider) {
        this.provider = provider;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        UUID accountUuid = event.getPlayer().getUniqueId();
        provider.getAccountMemberships(AccountTypes.PLAYER, accountUuid.toString())
                .thenAccept(memberships -> { /* apply or clear the rank */ });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // clear any cached rank state you keyed by the player UUID
    }
}
```

Register it in your plugin's `onEnable`:

```java
getServer().getPluginManager().registerEvents(new RankListener(provider), this);
```

**Folia / async safety.** Membership futures complete off the primary thread.
Keep your handlers thread‑safe and, when you must call main‑thread‑only Bukkit
API, schedule back onto the appropriate scheduler instead of calling it directly.

---

## 4. Architecture Warning — match the server's account binding

> [!WARNING]
> **Key a player's membership data by the account the provider hands you, account
> type `"player"` with the player UUID. Do not invent a per-profession account:
> MCIdentity keeps one character per player, and the profession worn is not an
> account.**

MCMembership stores memberships against an *account type* + *account UUID* pair,
and it has already bound players to account type `"player"` keyed by the player
UUID.

**Do this — take the binding from the provider:**

```java
provider.accountUuid(player.getUniqueId()).thenAccept(opt -> opt.ifPresent(accountUuid ->
        provider.grantMembership(provider.accountType(), accountUuid.toString(),
                "vip", expiresAt)));
```

**Rules for third‑party plugins:**

1. Read the account type from `provider.accountType()` and the account
   UUID from `provider.accountUuid(playerUuid)`. Use that pair for
   **all** membership calls rather than hard-coding `"player"`.
2. Load on `PlayerJoinEvent` and unload on `PlayerQuitEvent` (see
   [section 3](#3-bukkit-integration)).
3. `accountUuid(...)` completing **empty** means the player has no account right
   now. Hold your operation rather than guessing a key.

---

## 5. Custom account types — clan, guild, and beyond

Memberships are keyed by an *account type* + *account UUID* pair, and the
account type is **free-form**. MCMembership itself uses only
`AccountTypes.PLAYER` (`"player"`), so
any other plugin can pick its own type string and instantly get a fully separate
membership space for its own entities — no schema change and no extra plugin
required.

Pick one stable, lower-case snake_case type of at most 50 characters per entity kind,
and always key by the entity's own UUID; the SQL backends refuse anything else:

| Plugin | Account type | Account UUID |
| --- | --- | --- |
| MCMembership | `"player"` | The player UUID |
| A clan plugin | `"clan"` | The clan UUID |
| A guild plugin | `"guild"` | The guild UUID |

Because the pair is the key, a clan's memberships never collide with a guild's
or a player's — **each clan and each guild has its own memberships**, exactly
like each player does.

### 5.1 Example — clan memberships

A clan plugin that sells a `premium` clan upgrade (more land, more members)
stores it as a membership on the **clan UUID** under its own `"clan"` type:

```java
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

public class ClanPerkService {

    /** Account type owned by the clan plugin. */
    public static final String ACCOUNT_TYPE_CLAN = "clan";

    private final MCMembershipProvider provider;

    public ClanPerkService(MCMembershipProvider provider) {
        this.provider = provider;
    }

    /** 30 days of the "premium" clan upgrade, bound to THIS clan only. */
    /** The titles "premium", "founder_guild" and "war_pass" must exist, see createTitle. */
    public void grantPremium(UUID clanUuid) {
        Instant expiresAt = Instant.now().plus(30, ChronoUnit.DAYS);
        provider.grantMembership(ACCOUNT_TYPE_CLAN, clanUuid.toString(), "premium", expiresAt);
    }

    /** Gate a perk (e.g. a bigger land claim) behind the clan's membership. */
    public void applyLandBonus(UUID clanUuid) {
        provider.getAccountMemberships(ACCOUNT_TYPE_CLAN, clanUuid.toString())
                .thenApply(memberships -> memberships.stream().anyMatch(m -> m.type().equals("premium")))
                .thenAccept(isPremium -> { /* raise or reset the claim limit */ });
    }
}
```

### 5.2 Example — guild memberships

A guild plugin works the same way with its own `"guild"` type — for example a
permanent `founder_guild` status plus a seasonal `war_pass`:

```java
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

public class GuildStatusService {

    /** Account type owned by the guild plugin. */
    public static final String ACCOUNT_TYPE_GUILD = "guild";

    private final MCMembershipProvider provider;

    public GuildStatusService(MCMembershipProvider provider) {
        this.provider = provider;
    }

    public void markAsFounderGuild(UUID guildUuid) {
        // null expiry == permanent membership.
        provider.grantMembership(ACCOUNT_TYPE_GUILD, guildUuid.toString(), "founder_guild", null);
    }

    public void grantWarPass(UUID guildUuid) {
        Instant seasonEnd = Instant.now().plus(90, ChronoUnit.DAYS);
        provider.grantMembership(ACCOUNT_TYPE_GUILD, guildUuid.toString(), "war_pass", seasonEnd);
    }

    public void endWarSeason(UUID guildUuid) {
        provider.revokeMembership(ACCOUNT_TYPE_GUILD, guildUuid.toString(), "war_pass");
    }
}
```

**Rules for custom account types:**

1. Choose one stable, lower-case account type per entity kind (`"clan"`,
   `"guild"`, `"town"`, ...) and never reuse another plugin's type for your own
   entities.
2. Key by the entity's own UUID. Do not key clan or guild data by a player UUID;
   members change, the entity stays.
3. Memberships expire on their own (`endedTime`); revoke explicitly only when
   the entity loses the membership early (e.g. the clan is disbanded).
