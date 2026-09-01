# Developer API Usage

[← Back to README](../../README.md)

This guide explains how to integrate a **new custom plugin** (for example a shop,
perk, or rank system) with **MCMembership**. The membership system is exposed
through the pure‑Java `api`/`common` modules and the shared Bukkit layer in
`bukkit`, all published to GitHub Packages.

> MCMembership binds every membership to an **MCIdentity identity**, so it in turn
> depends on [MCIdentity](https://github.com/MCOriax/mcidentity). See the
> [MCIdentity API guide](https://github.com/MCOriax/mcidentity/blob/master/wiki/api.md)
> for how identities are equipped and unequipped.

**Contents**

1. [Dependency Import](#1-dependency-import)
2. [API Usage](#2-api-usage)
3. [Bukkit Integration](#3-bukkit-integration)
4. [Architecture Warning — one identity is one account](#4-architecture-warning--one-identity-is-one-account)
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

### 1.2 Declare the dependencies (`compileOnly`, version `1.1.0`)

MCMembership is present on the server at runtime, so you compile against it but
do **not** bundle/shade it — use the `compileOnly` configuration. The published
coordinates are group `io.github.mcnaberius`, version `1.1.0`:

```groovy
// build.gradle
dependencies {
    // MCMembership — provided by the server at runtime, so compileOnly only.
    compileOnly 'io.github.mcnaberius:api:1.1.0'      // interfaces & models
    compileOnly 'io.github.mcnaberius:common:1.1.0'   // MCMembershipProvider + data layer
    compileOnly 'io.github.mcnaberius:bukkit:1.1.0'   // shared plugin bootstrap

    // Your own server platform API (example)
    compileOnly 'org.spigotmc:spigot-api:1.20.1-R0.1-SNAPSHOT'
}
```

> The jar file names are `mcmembership-api-1.1.0.jar`,
> `mcmembership-common-1.1.0.jar`, and `mcmembership-bukkit-1.1.0.jar` (set
> via `archivesName`), but the resolvable **Maven artifactIds** are `api`,
> `common`, and `bukkit` as shown above.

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

All membership data flows through
`io.github.mcnaberius.common.MCMembershipProvider`. Unlike a static singleton,
the provider is owned by the running plugin and reached through the Bukkit plugin
manager. Cast the plugin to the shared
`io.github.mcnaberius.bukkit.AbstractMCMembershipPlugin` base so your code works
identically on SpigotMC, PaperMC, and Folia:

```java
import io.github.mcnaberius.bukkit.AbstractMCMembershipPlugin;
import io.github.mcnaberius.common.MCMembershipProvider;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

Plugin raw = Bukkit.getPluginManager().getPlugin("MCMembership");
if (!(raw instanceof AbstractMCMembershipPlugin membership)) {
    // MCMembership is not loaded — do not touch the API.
    return;
}
MCMembershipProvider provider = membership.getProvider();
if (provider == null) {
    // MCMembership loaded but its database failed to come up.
    return;
}
```

> **Threading.** Every database operation returns a `CompletableFuture<…>` and
> completes on an asynchronous thread. Do the membership work inside the future's
> callbacks, but hop back to the server thread (Bukkit scheduler, or the
> region/global scheduler on Folia) before calling any thread‑confined Bukkit
> API such as inventories or entities.

The membership account is identified by an **account type** and an **account
UUID**. When integrating with MCIdentity, the account type is the constant
`"identity"` (exposed as
`io.github.mcnaberius.api.model.AccountTypes.IDENTITY`) and the
account UUID is the **identity UUID**, not the player UUID — see
[section 4](#4-architecture-warning--one-identity-is-one-account). The account
type is free-form, so any other plugin can bind memberships to its own entities
by choosing its own type — see
[section 5](#5-custom-account-types--clan-guild-and-beyond).

### 2.1 Check — is a membership active?

```java
import io.github.mcnaberius.api.model.AccountTypes;
import java.util.UUID;

UUID identityUuid = /* the player's active identity */;

provider.hasActiveMembership(AccountTypes.IDENTITY, identityUuid.toString(), "vip")
        .thenAccept(isVip -> {
            if (isVip) {
                // grant the VIP perk for this identity
            }
        });
```

### 2.2 Fetch — list an account's active memberships

`getAccountMemberships` returns only the currently active (non‑expired)
memberships and caches the result:

```java
import io.github.mcnaberius.api.model.Membership;
import java.util.List;

provider.getAccountMemberships(AccountTypes.IDENTITY, identityUuid.toString())
        .thenAccept(memberships -> {
            for (Membership m : memberships) {
                String type = m.type();          // e.g. "vip"
                var endedTime = m.endedTime();    // null == permanent
            }
        });
```

The `Membership` record carries `accountType`, `accountUuid`, `type`,
`endedTime` (nullable — `null` means the membership never expires), and
`updatedAt`.

### 2.3 Grant / extend — persist a membership

`grantMembership` inserts or updates a membership and invalidates the cache. Pass
`null` for the expiry to make it permanent:

```java
import java.time.Instant;
import java.time.temporal.ChronoUnit;

// 30-day VIP for this identity:
Instant expiresAt = Instant.now().plus(30, ChronoUnit.DAYS);
provider.grantMembership(AccountTypes.IDENTITY, identityUuid.toString(), "vip", expiresAt)
        .thenAccept(saved -> { /* saved is the persisted Membership */ });

// Permanent membership (never expires):
provider.grantMembership(AccountTypes.IDENTITY, identityUuid.toString(), "founder", null);
```

### 2.4 Revoke — archive a membership

`revokeMembership` moves the membership to the archive table and invalidates the
cache:

```java
provider.revokeMembership(AccountTypes.IDENTITY, identityUuid.toString(), "vip")
        .thenRun(() -> { /* the VIP membership has been revoked and archived */ });
```

<details>
<summary><strong>Full <code>MCMembershipProvider</code> method reference</strong></summary>

<details>
<summary><code>hasActiveMembership(String accountType, String accountUuid, String type)</code></summary>

- **Description**: Checks whether the account has an active membership of the given type.
- **Parameters**:
    - `accountType`: The account type (e.g., `"identity"`).
    - `accountUuid`: The account UUID (the identity UUID).
    - `type`: The membership type (e.g., `"vip"`).
- **Return Type**: `CompletableFuture<Boolean>`
</details>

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

- **Description**: Revokes an active membership, archives it, and invalidates the cache.
- **Parameters**:
    - `accountType`: The account type.
    - `accountUuid`: The account UUID.
    - `type`: The membership type.
- **Return Type**: `CompletableFuture<Void>`
</details>

<details>
<summary><code>shutdown()</code></summary>

- **Description**: Clears the cache and closes the database. Called by MCMembership on disable; third‑party plugins should not invoke it.
- **Return Type**: `CompletableFuture<Void>`
</details>

</details>

---

## 3. Bukkit Integration

MCMembership already listens to MCIdentity's `MCIdentityEquipEvent` and
`MCIdentityUnequipEvent` and keeps each identity's membership cache warm. When
you build your own perk/rank plugin on top of MCMembership, hook the **same
MCIdentity events** so you load and unload your data at the exact moments an
identity becomes (in)active.

```java
package com.example.rank;

import io.github.mcnaberius.api.model.AccountTypes;
import io.github.mcnaberius.common.MCMembershipProvider;
import io.github.mcoriax.mcidentity.bukkit.event.MCIdentityEquipEvent;
import io.github.mcoriax.mcidentity.bukkit.event.MCIdentityUnequipEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.UUID;

public class RankListener implements Listener {

    private final MCMembershipProvider provider;

    public RankListener(MCMembershipProvider provider) {
        this.provider = provider;
    }

    // Fired when a player equips an identity. Load THAT identity's memberships.
    @EventHandler
    public void onEquip(MCIdentityEquipEvent event) {
        UUID identityUuid = event.getIdentityUuid();   // bind data to THIS uuid
        provider.hasActiveMembership(AccountTypes.IDENTITY,
                identityUuid.toString(), "vip")
                .thenAccept(isVip -> { /* apply or clear the rank */ });
    }

    // Fired when a player unequips an identity. Unload its rank state.
    @EventHandler
    public void onUnequip(MCIdentityUnequipEvent event) {
        UUID identityUuid = event.getIdentityUuid();
        // clear any cached rank state you keyed by identityUuid
    }
}
```

Register it in your plugin's `onEnable`:

```java
getServer().getPluginManager().registerEvents(new RankListener(provider), this);
```

**Folia / async safety.** MCIdentity's events mark themselves asynchronous
whenever they are fired off the primary thread. Keep your handlers thread‑safe
and, when you must call main‑thread‑only Bukkit API, schedule back onto the
appropriate scheduler instead of calling it directly.

---

## 4. Architecture Warning — one identity is one account

> [!WARNING]
> **Each identity is an entirely separate character. Key your membership data by
> the Identity UUID with account type `"identity"`, never by the base Player
> UUID.**

MCMembership stores memberships against an *account type* + *account UUID* pair.
For MCIdentity integration the account type is `"identity"` and the account UUID
is the **identity UUID** — because a single player owns many identities and each
one is a distinct account. Switching identities is a full context switch.

**Do this — key data by the Identity UUID:**

```java
// CORRECT: the membership belongs to the identity, not the human behind it.
UUID identityUuid = event.getIdentityUuid();          // from equip/unequip events
provider.grantMembership(AccountTypes.IDENTITY,
        identityUuid.toString(), "vip", expiresAt);
```

**Never do this — keying by the Player UUID:**

```java
// WRONG: every identity this player owns would share ONE membership.
provider.grantMembership("player", player.getUniqueId().toString(), "vip", expiresAt);
```

Consequences of keying by `Player#getUniqueId()`:

- Membership statuses, ranks, and perks leak across characters that are meant to
  be independent.
- Perks earned on one identity appear on all of the player's other identities.
- Per‑character progression and balancing become impossible.

**Rules for third‑party plugins:**

1. Resolve the current identity from MCIdentity (read `event.getIdentityUuid()`
   from the equip/unequip events, or
   `MCIdentityProvider.instance.getActiveIdentity(playerUuid)`) and use that UUID
   as the account UUID for **all** membership calls, with account type
   `AccountTypes.IDENTITY`.
2. Load a character's membership on `MCIdentityEquipEvent` and unload it on
   `MCIdentityUnequipEvent`.
3. Even the default state is its own identity with its own UUID — if no identity
   is active, hold your operation until one is equipped.

---

## 5. Custom account types — clan, guild, and beyond

Memberships are keyed by an *account type* + *account UUID* pair, and the
account type is **free-form**. MCMembership itself only uses
`AccountTypes.IDENTITY` (`"identity"`), so any other plugin can pick its own
type string and instantly get a fully separate membership space for its own
entities — no schema change and no extra plugin required.

Pick one stable, lower-case type per entity kind and always key by the entity's
own UUID:

| Plugin | Account type | Account UUID |
| --- | --- | --- |
| MCMembership (built-in) | `"identity"` | The MCIdentity identity UUID |
| A clan plugin | `"clan"` | The clan UUID |
| A guild plugin | `"guild"` | The guild UUID |

Because the pair is the key, a clan's memberships never collide with a guild's
or an identity's — **each clan and each guild has its own memberships**, exactly
like each identity does.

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
    public void grantPremium(UUID clanUuid) {
        Instant expiresAt = Instant.now().plus(30, ChronoUnit.DAYS);
        provider.grantMembership(ACCOUNT_TYPE_CLAN, clanUuid.toString(), "premium", expiresAt);
    }

    /** Gate a perk (e.g. a bigger land claim) behind the clan's membership. */
    public void applyLandBonus(UUID clanUuid) {
        provider.hasActiveMembership(ACCOUNT_TYPE_CLAN, clanUuid.toString(), "premium")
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
2. Key by the entity's own UUID. Do not key clan or guild data by a player or
   identity UUID — members change, the entity stays.
3. Memberships expire on their own (`endedTime`); revoke explicitly only when
   the entity loses the membership early (e.g. the clan is disbanded).
