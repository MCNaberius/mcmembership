package io.github.mcnaberius.mcmembership.common;

import io.github.mcengine.mclibs.api.log.LogActor;
import io.github.mcengine.mclibs.common.log.LogContext;
import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.Title;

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

    private final MembershipListener listener;

    private final Set<CompletableFuture<?>> running = ConcurrentHashMap.newKeySet();

    /**
     * @param database where memberships are kept
     * @param cache    the cache to keep in step
     * @param titles   what can be given
     * @param listener hears of every saved change
     */
    public MembershipChanges(IMembershipDatabase database, MembershipCache cache, Titles titles,
                             MembershipListener listener) {
        this.database = Objects.requireNonNull(database, "database");
        this.cache = Objects.requireNonNull(cache, "cache");
        this.titles = Objects.requireNonNull(titles, "titles");
        this.listener = Objects.requireNonNull(listener, "listener");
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
                .thenCompose(found -> this.database
                        .addOrUpdateMembership(accountType, accountUuid, found, endedTime, givenBy)
                        .thenApply(membership -> {
                            this.cache.invalidate(accountType, accountUuid);
                            this.listener.granted(membership, found);
                            return membership;
                        })));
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
                .thenCompose(found -> this.database.revokeMembership(accountType, accountUuid, found)
                        .thenApply(revoked -> {
                            this.cache.invalidate(accountType, accountUuid);
                            if (revoked) {
                                this.listener.revoked(accountType, accountUuid, found);
                            }
                            return revoked;
                        })));
    }

    /**
     * Takes away the memberships that have ended.
     *
     * @return a future with what this call took away
     */
    public CompletableFuture<List<Membership>> expire() {
        return track(this.database.expireMemberships(Instant.now()).thenCompose(ended -> {
            ended.forEach(membership -> this.cache.invalidate(membership.accountType(), membership.accountUuid()));
            return ended.isEmpty() ? CompletableFuture.completedFuture(ended)
                    : this.titles.list().handle((titles, failure) -> {
                        if (failure == null) {
                            ended.forEach(membership -> tellExpired(membership, titles));
                        }
                        return ended;
                    });
        }));
    }

    private void tellExpired(Membership membership, List<Title> titles) {
        titles.stream().filter(title -> title.id().equals(membership.titleId())).findFirst()
                .ifPresent(title -> this.listener.expired(membership, title));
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
