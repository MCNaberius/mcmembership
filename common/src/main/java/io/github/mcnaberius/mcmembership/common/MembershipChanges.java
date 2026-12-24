package io.github.mcnaberius.mcmembership.common;

import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.api.model.Membership;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Writes memberships and drops the changed account from the cache.
 */
public final class MembershipChanges {

    private final IMembershipDatabase database;

    private final MembershipCache cache;

    private final Set<CompletableFuture<?>> running = ConcurrentHashMap.newKeySet();

    /**
     * @param database where memberships are kept
     * @param cache    the cache to keep in step
     */
    public MembershipChanges(IMembershipDatabase database, MembershipCache cache) {
        this.database = Objects.requireNonNull(database, "database");
        this.cache = Objects.requireNonNull(cache, "cache");
    }

    /**
     * Grants or extends a membership.
     *
     * @param accountType the account type
     * @param accountUuid the account UUID
     * @param type        the membership type
     * @param endedTime   when it expires, or null if permanent
     * @return a future with the saved membership
     */
    public CompletableFuture<Membership> grant(String accountType, String accountUuid, String type, Instant endedTime) {
        return track(this.database.addOrUpdateMembership(accountType, accountUuid, type, endedTime).thenApply(membership -> {
            this.cache.invalidate(accountType, accountUuid);
            return membership;
        }));
    }

    /**
     * Revokes a membership and moves it to the archive.
     *
     * @param accountType the account type
     * @param accountUuid the account UUID
     * @param type        the membership type
     * @return a future that completes once it is archived
     */
    public CompletableFuture<Void> revoke(String accountType, String accountUuid, String type) {
        return track(this.database.archiveMembership(accountType, accountUuid, type)
                .thenRun(() -> this.cache.invalidate(accountType, accountUuid)));
    }

    /**
     * Waits for the writes under way, so the database is closed after them.
     *
     * @return a future that completes when they all ended, and fails when one of them failed
     */
    public CompletableFuture<Void> finish() {
        return CompletableFuture.allOf(this.running.toArray(CompletableFuture[]::new));
    }

    private <T> CompletableFuture<T> track(CompletableFuture<T> write) {
        this.running.add(write);
        write.whenComplete((result, error) -> this.running.remove(write));
        return write;
    }
}
