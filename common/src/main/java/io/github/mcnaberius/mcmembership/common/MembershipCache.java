package io.github.mcnaberius.mcmembership.common;

import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.api.model.Membership;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The active memberships of each account, read through to the database.
 */
public final class MembershipCache {

    /** How long an answer is used, so a change made on another server shows after this time. */
    private static final Duration MAX_AGE = Duration.ofSeconds(60);

    private final IMembershipDatabase database;

    private final Clock clock;

    /**
     * Reads by "accountType:accountUuid". A read under way is held too, so one that is
     * invalidated while it runs is never used again.
     */
    private final ConcurrentHashMap<String, Entry> cache = new ConcurrentHashMap<>();

    /**
     * @param database where memberships are kept
     */
    public MembershipCache(IMembershipDatabase database) {
        this(database, Clock.systemUTC());
    }

    MembershipCache(IMembershipDatabase database, Clock clock) {
        this.database = Objects.requireNonNull(database, "database");
        this.clock = clock;
    }

    /**
     * Gets the active memberships of an account, from the cache when it holds a fresh answer.
     *
     * @param accountType the account type
     * @param accountUuid the account UUID
     * @return a future with the active memberships
     */
    public CompletableFuture<List<Membership>> get(String accountType, String accountUuid) {
        String key = key(accountType, accountUuid);
        Entry entry = this.cache.compute(key, (ignored, held) -> held != null && !isStale(held) ? held
                : new Entry(this.database.getActiveMemberships(accountType, accountUuid), this.clock.instant()));
        return entry.memberships()
                .whenComplete((memberships, error) -> {
                    if (error != null) {
                        this.cache.remove(key, entry);
                    }
                })
                .thenApply(this::active);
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

    /** Drops every account, after a title changed. */
    public void clear() {
        this.cache.clear();
    }

    /**
     * Evicts the answers that are too old to be used. Run it off the main thread.
     */
    public void prune() {
        this.cache.values().removeIf(this::isStale);
    }

    private boolean isStale(Entry entry) {
        return entry.readAt().plus(MAX_AGE).isBefore(this.clock.instant());
    }

    private List<Membership> active(List<Membership> memberships) {
        Instant now = this.clock.instant();
        return memberships.stream()
                .filter(m -> m.endedTime() == null || m.endedTime().isAfter(now))
                .toList();
    }

    private static String key(String accountType, String accountUuid) {
        return accountType + ":" + accountUuid;
    }

    private record Entry(CompletableFuture<List<Membership>> memberships, Instant readAt) {
    }
}
