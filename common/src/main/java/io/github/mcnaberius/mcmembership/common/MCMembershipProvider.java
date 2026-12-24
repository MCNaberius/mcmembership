package io.github.mcnaberius.mcmembership.common;

import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.api.model.Membership;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The entry point to memberships for this plugin and every other one: a cache of
 * each account's active memberships in front of the database. Write through it, so
 * the cache never serves stale data.
 */
public class MCMembershipProvider {

    private final IMembershipDatabase database;

    /**
     * Memberships by "accountType:accountUuid", active when they were loaded.
     */
    private final ConcurrentHashMap<String, List<Membership>> cache = new ConcurrentHashMap<>();

    /**
     * Constructs a new MCMembershipProvider instance.
     *
     * @param database The database memberships are kept in.
     */
    public MCMembershipProvider(IMembershipDatabase database) {
        this.database = database;
    }

    /**
     * Retrieves all active memberships for an account, from the cache when it holds them.
     *
     * @param accountType The account type (e.g., player, guild).
     * @param accountUuid The account UUID.
     * @return A CompletableFuture containing a list of active Memberships.
     */
    public CompletableFuture<List<Membership>> getAccountMemberships(String accountType, String accountUuid) {
        String key = key(accountType, accountUuid);
        List<Membership> cached = this.cache.get(key);
        if (cached != null) {
            return CompletableFuture.completedFuture(active(cached));
        }
        return this.database.getActiveMemberships(accountType, accountUuid).thenApply(memberships -> {
            List<Membership> active = active(memberships);
            this.cache.put(key, active);
            return active;
        });
    }

    /**
     * Grants or extends a membership.
     *
     * @param accountType The account type.
     * @param accountUuid The account UUID.
     * @param type        The membership type.
     * @param endedTime   The expiration time, or null if permanent.
     * @return A CompletableFuture with the saved Membership.
     */
    public CompletableFuture<Membership> grantMembership(String accountType, String accountUuid, String type, Instant endedTime) {
        return this.database.addOrUpdateMembership(accountType, accountUuid, type, endedTime).thenApply(membership -> {
            invalidateCache(accountType, accountUuid);
            return membership;
        });
    }

    /**
     * Revokes a membership and moves it to the archive.
     *
     * @param accountType The account type.
     * @param accountUuid The account UUID.
     * @param type        The membership type.
     * @return A CompletableFuture that completes once it is archived.
     */
    public CompletableFuture<Void> revokeMembership(String accountType, String accountUuid, String type) {
        return this.database.archiveMembership(accountType, accountUuid, type)
                .thenRun(() -> invalidateCache(accountType, accountUuid));
    }

    /**
     * Drops one account from the cache, so the next lookup reads the database.
     *
     * @param accountType The account type.
     * @param accountUuid The account UUID.
     */
    public void invalidateCache(String accountType, String accountUuid) {
        this.cache.remove(key(accountType, accountUuid));
    }

    /**
     * Evicts cached accounts that hold at least one membership whose expiration
     * time has passed, so the next lookup re-reads fresh data from the database.
     * Intended to be run periodically off the main thread.
     */
    public void pruneExpired() {
        Instant now = Instant.now();
        this.cache.values().removeIf(memberships ->
                memberships.stream().anyMatch(m -> m.endedTime() != null && m.endedTime().isBefore(now)));
    }

    /**
     * Clears the cache and closes the database.
     *
     * @return A CompletableFuture that completes once the database is closed.
     */
    public CompletableFuture<Void> shutdown() {
        this.cache.clear();
        return this.database.close();
    }

    /**
     * Drops the memberships that have expired by now.
     */
    private static List<Membership> active(List<Membership> memberships) {
        Instant now = Instant.now();
        return memberships.stream()
                .filter(m -> m.endedTime() == null || m.endedTime().isAfter(now))
                .toList();
    }

    private static String key(String accountType, String accountUuid) {
        return accountType + ":" + accountUuid;
    }
}
