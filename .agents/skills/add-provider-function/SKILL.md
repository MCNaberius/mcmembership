---
name: add-provider-function
description: Add one public function to MCMembershipProvider, the API file of MCMembership, with its test and its user skill. Use when another plugin, the command or a tool needs something the provider does not offer.
metadata:
  tags: agents/skill area/api
  related: "module-boundaries"
  updated: "2026-12-24"
---

# Add a Provider Function

Outcome: one new function in `MCMembershipProvider` that other plugins and this plugin can call.

## When to Use

- Another plugin needs data or an action of MCMembership.
- The command, listener or a tool would otherwise reach the database for something other plugins need too.

Not for something only one internal class uses.

## Steps

Main sources are under `common/src/main/java/io/github/mcnaberius/mcmembership/common/`.

1. **Put the work in its class.** The provider only calls it.

   | The function | The work goes in |
   |---|---|
   | reads memberships of an account | `MembershipCache` |
   | writes memberships | `MembershipChanges`, which invalidates the cache after the write |
   | needs a new database operation | `IMembershipDatabase` in `api`, implemented by `AbstractJdbcMembershipDatabase`, `MCMembershipMongoDB` and `MCMembershipCentral` |
   | asks which account a player is | `MembershipAccountSource` in `api` |
   | needs a player, a world or a menu | a small interface in `common`, implemented in `bukkit` |

2. **Add the function** to `MCMembershipProvider.java`. It guards at most once, makes one call and returns. No loop, stream, cache, lock, log, SQL, HTTP or scheduling. Example:

   ```java
   /**
    * Forgets the memberships of one account, so the next read asks the database.
    *
    * @param accountType the account type
    * @param accountUuid the account UUID as text
    */
   public void invalidateCache(String accountType, String accountUuid) {
       cache.invalidate(accountType, accountUuid);
   }
   ```

3. **Document it there only.** The Javadoc says what it does, each parameter and whether it may be `null`, what the future holds and when it fails. The class comment already covers threads.
4. **Use it.** `MCMembershipLifecycle` passes the provider to the command, listener and tool port by constructor. Replace what they called before.
5. **Test** the class that does the work, under `common/src/test/java/`. `MCMembershipProviderTest` reads the source of the provider and fails on loops, streams, locks and static instances.
6. **Update the user skill** in the same commit. `skills/mcmembership-*/SKILL.md` hold one job each for developers of other plugins (check, grant, revoke). Add the exact signature to the skill of that job, or add `skills/mcmembership-{verb}-{noun}/SKILL.md` in the same shape. The website publishes these files, so write only what a caller needs, and compile each Java example.
7. **Update the docs**: `wiki/information/api.md`, and the `common/` row of `.agents/architecture/repository-map.md` for a new class. A changed or removed function breaks other plugins: say so in the history entry.

## Verification

- `./gradlew build` passes. It needs `GITHUB_ACTOR` and `GITHUB_TOKEN` (`read:packages`) in the environment, because the MCLibs libraries come from GitHub Packages.
- The function and its signature appear in a file under `skills/`.
