package io.github.mcnaberius.mcmembership.common;

import io.github.mcengine.mclibs.api.log.LogActor;
import io.github.mcengine.mclibs.common.log.LogContext;
import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.api.model.Membership;

import java.time.Instant;
import java.util.List;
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

    private final Titles titles;

    private final Set<CompletableFuture<?>> running = ConcurrentHashMap.newKeySet();

    /**
     * @param database where memberships are kept
     * @param cache    the cache to keep in step
     * @param titles   what can be given
     */
    public MembershipChanges(IMembershipDatabase database, MembershipCache cache, Titles titles) {
        this.database = Objects.requireNonNull(database, "database");
        this.cache = Objects.requireNonNull(cache, "cache");
        this.titles = Objects.requireNonNull(titles, "titles");
    }

    /**
     * Grants or extends a membership.
     *
     * @param accountType the account type
     * @param accountUuid the account UUID
     * @param title       the name of an existing title
     * @param endedTime   when it expires, or null if permanent
     * @return a future with the saved membership
     */
    public CompletableFuture<Membership> grant(String accountType, String accountUuid, String title, Instant endedTime) {
        // Asked here, because another thread goes on after the title was read.
        String givenBy = name(LogContext.current().actor());
        return track(this.titles.require(title)
                .thenCompose(found -> this.database.addOrUpdateMembership(accountType, accountUuid, found, endedTime, givenBy))
                .thenApply(membership -> {
                    this.cache.invalidate(accountType, accountUuid);
                    return membership;
                }));
    }

    /**
     * Revokes a membership.
     *
     * @param accountType the account type
     * @param accountUuid the account UUID
     * @param title       the name of the title
     * @return a future with false when the account did not hold it
     */
    public CompletableFuture<Boolean> revoke(String accountType, String accountUuid, String title) {
        return track(this.titles.require(title)
                .thenCompose(found -> this.database.revokeMembership(accountType, accountUuid, found))
                .thenApply(revoked -> {
                    this.cache.invalidate(accountType, accountUuid);
                    return revoked;
                }));
    }

    /**
     * Takes away the memberships that have ended.
     *
     * @return a future with what this call took away
     */
    public CompletableFuture<List<Membership>> expire() {
        return track(this.database.expireMemberships(Instant.now()).thenApply(ended -> {
            ended.forEach(membership -> this.cache.invalidate(membership.accountType(), membership.accountUuid()));
            return ended;
        }));
    }

    /**
     * Waits for the writes under way, so the database is closed after them.
     *
     * @return a future that completes when they all ended, and fails when one of them failed
     */
    public CompletableFuture<Void> finish() {
        return CompletableFuture.allOf(this.running.toArray(CompletableFuture[]::new));
    }

    private static String name(LogActor actor) {
        if (actor.name() != null) {
            return actor.name();
        }
        return actor.id() == null ? actor.type() : "AI for " + actor.id();
    }

    private <T> CompletableFuture<T> track(CompletableFuture<T> write) {
        this.running.add(write);
        write.whenComplete((result, error) -> this.running.remove(write));
        return write;
    }
}
