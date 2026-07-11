package io.github.mcnaberius.common;

import io.github.mcnaberius.api.database.IMembershipDatabase;
import io.github.mcnaberius.api.model.Membership;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The central manager for membership data, handling caching and interactions with the database.
 */
public class MCMembershipManager {

    /**
     * The database interface for data retrieval and storage.
     */
    private final IMembershipDatabase database;

    /**
     * A simple concurrent cache mapping "accountType:accountUuid" to a list of active memberships.
     */
    private final ConcurrentHashMap<String, List<Membership>> activeMembershipsCache;

    /**
     * Constructs a new MCMembershipManager instance.
     *
     * @param database The database interface for data retrieval and storage.
     */
    public MCMembershipManager(IMembershipDatabase database) {
        this.database = database;
        this.activeMembershipsCache = new ConcurrentHashMap<>();
    }

    /**
     * Retrieves all active memberships for a specific account.
     * Uses cache if available, otherwise fetches from the database.
     *
     * @param accountType The type of the account (e.g., player, guild).
     * @param accountUuid The unique identifier for the account.
     * @return A CompletableFuture containing a list of active Memberships.
     */
    public CompletableFuture<List<Membership>> fetchAccountMemberships(String accountType, String accountUuid) {
        String cacheKey = getCacheKey(accountType, accountUuid);
        
        if (activeMembershipsCache.containsKey(cacheKey)) {
            return CompletableFuture.completedFuture(activeMembershipsCache.get(cacheKey));
        }

        return this.database.getActiveMemberships(accountType, accountUuid).thenApply(memberships -> {
            // Filter and cache only the ones that are currently active
            List<Membership> activeOnly = memberships.stream()
                    .filter(m -> m.endedTime() == null || m.endedTime().isAfter(Instant.now()))
                    .toList();
            activeMembershipsCache.put(cacheKey, activeOnly);
            return activeOnly;
        });
    }

    /**
     * Grants or updates a membership for an account and invalidates the cache.
     *
     * @param accountType The type of the account.
     * @param accountUuid The unique identifier for the account.
     * @param type        The type of membership.
     * @param endedTime   The expiration time of the membership, or null if permanent.
     * @return A CompletableFuture containing the saved Membership.
     */
    public CompletableFuture<Membership> grantMembership(String accountType, String accountUuid, String type, Instant endedTime) {
        return this.database.addOrUpdateMembership(accountType, accountUuid, type, endedTime).thenApply(membership -> {
            invalidateCache(accountType, accountUuid);
            return membership;
        });
    }

    /**
     * Revokes an active membership, archives it, and invalidates the cache.
     *
     * @param accountType The type of the account.
     * @param accountUuid The unique identifier for the account.
     * @param type        The type of membership.
     * @return A CompletableFuture representing the revoke task.
     */
    public CompletableFuture<Void> revokeMembership(String accountType, String accountUuid, String type) {
        return this.database.archiveMembership(accountType, accountUuid, type).thenRun(() -> {
            invalidateCache(accountType, accountUuid);
        });
    }
    
    /**
     * Clears the cache for a specific account, usually called upon player disconnect or data updates.
     * * @param accountType The type of the account.
     * @param accountUuid The unique identifier for the account.
     */
    public void invalidateCache(String accountType, String accountUuid) {
        this.activeMembershipsCache.remove(getCacheKey(accountType, accountUuid));
    }

    /**
     * Clears the entire membership cache.
     */
    public void clearCache() {
        this.activeMembershipsCache.clear();
    }

    /**
     * Evicts cached accounts that hold at least one membership whose expiration
     * time has passed, so the next lookup re-reads fresh data from the database.
     * Intended to be run periodically off the main thread.
     */
    public void pruneExpired() {
        Instant now = Instant.now();
        this.activeMembershipsCache.values().removeIf(memberships ->
                memberships.stream().anyMatch(m -> m.endedTime() != null && m.endedTime().isBefore(now)));
    }

    /**
     * Generates a unique cache key for an account based on type and UUID.
     * * @param accountType The account type.
     * @param accountUuid The account UUID.
     * @return A formatted cache key string.
     */
    private String getCacheKey(String accountType, String accountUuid) {
        return accountType + ":" + accountUuid;
    }
}
