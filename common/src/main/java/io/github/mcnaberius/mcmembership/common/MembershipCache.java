package io.github.mcnaberius.mcmembership.common;

import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.api.model.Membership;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The active memberships of each account, read through to the database.
 */
public final class MembershipCache {

    private final IMembershipDatabase database;

    /**
     * Memberships by "accountType:accountUuid", active when they were loaded.
     */
    private final ConcurrentHashMap<String, List<Membership>> cache = new ConcurrentHashMap<>();

    /**
     * @param database where memberships are kept
     */
    public MembershipCache(IMembershipDatabase database) {
        this.database = Objects.requireNonNull(database, "database");
    }

    /**
     * Gets the active memberships of an account, from the cache when it holds them.
     *
     * @param accountType the account type
     * @param accountUuid the account UUID
     * @return a future with the active memberships
     */
    public CompletableFuture<List<Membership>> get(String accountType, String accountUuid) {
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
     * Drops one account, so the next lookup reads the database.
     *
     * @param accountType the account type
     * @param accountUuid the account UUID
     */
    public void invalidate(String accountType, String accountUuid) {
        this.cache.remove(key(accountType, accountUuid));
    }

    /**
     * Evicts the accounts that hold an expired membership. Run it off the main thread.
     */
    public void pruneExpired() {
        Instant now = Instant.now();
        this.cache.values().removeIf(memberships ->
                memberships.stream().anyMatch(m -> m.endedTime() != null && m.endedTime().isBefore(now)));
    }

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
