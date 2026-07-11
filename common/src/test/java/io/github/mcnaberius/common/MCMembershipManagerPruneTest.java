package io.github.mcnaberius.common;

import io.github.mcnaberius.api.database.IMembershipDatabase;
import io.github.mcnaberius.api.model.Membership;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Verifies {@link MCMembershipManager#pruneExpired()} evicts cached accounts
 * whose memberships have expired while leaving still-valid accounts cached.
 */
class MCMembershipManagerPruneTest {

    private static final String IDENTITY = "identity";

    @Test
    @DisplayName("pruneExpired evicts expired accounts but keeps permanent ones cached")
    void pruneExpiredEvictsOnlyExpired() throws InterruptedException {
        CountingDatabase database = new CountingDatabase();
        // Account A expires shortly; account B never expires.
        String expiringUuid = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa";
        String permanentUuid = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb";
        database.put(expiringUuid, new Membership(IDENTITY, expiringUuid, "vip",
                Instant.now().plusMillis(200), Instant.now()));
        database.put(permanentUuid, new Membership(IDENTITY, permanentUuid, "vip",
                null, Instant.now()));

        MCMembershipManager manager = new MCMembershipManager(database);

        // Warm both accounts into the cache (one DB read each).
        manager.fetchAccountMemberships(IDENTITY, expiringUuid).join();
        manager.fetchAccountMemberships(IDENTITY, permanentUuid).join();
        assertEquals(1, database.callCount(expiringUuid));
        assertEquals(1, database.callCount(permanentUuid));

        // Second lookups are served from cache — no additional DB reads.
        manager.fetchAccountMemberships(IDENTITY, expiringUuid).join();
        manager.fetchAccountMemberships(IDENTITY, permanentUuid).join();
        assertEquals(1, database.callCount(expiringUuid));
        assertEquals(1, database.callCount(permanentUuid));

        // Let account A's membership lapse, then prune.
        Thread.sleep(300);
        manager.pruneExpired();

        // Expired account is re-read from the database; permanent one stays cached.
        manager.fetchAccountMemberships(IDENTITY, expiringUuid).join();
        manager.fetchAccountMemberships(IDENTITY, permanentUuid).join();
        assertEquals(2, database.callCount(expiringUuid));
        assertEquals(1, database.callCount(permanentUuid));
    }

    /**
     * Minimal {@link IMembershipDatabase} that serves preset memberships and
     * counts how many times each account is read.
     */
    private static final class CountingDatabase implements IMembershipDatabase {

        private final Map<String, Membership> data = new ConcurrentHashMap<>();
        private final Map<String, Integer> calls = new ConcurrentHashMap<>();

        void put(String accountUuid, Membership membership) {
            data.put(accountUuid, membership);
        }

        int callCount(String accountUuid) {
            return calls.getOrDefault(accountUuid, 0);
        }

        @Override
        public CompletableFuture<List<Membership>> getActiveMemberships(String accountType, String accountUuid) {
            calls.merge(accountUuid, 1, Integer::sum);
            Membership membership = data.get(accountUuid);
            return CompletableFuture.completedFuture(membership == null ? List.of() : List.of(membership));
        }

        @Override
        public CompletableFuture<Void> initialize() {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<Void> close() {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<Membership> addOrUpdateMembership(String accountType, String accountUuid, String type, Instant endedTime) {
            throw new UnsupportedOperationException();
        }

        @Override
        public CompletableFuture<Optional<Membership>> getMembership(String accountType, String accountUuid, String type) {
            throw new UnsupportedOperationException();
        }

        @Override
        public CompletableFuture<Void> archiveMembership(String accountType, String accountUuid, String type) {
            throw new UnsupportedOperationException();
        }
    }
}
