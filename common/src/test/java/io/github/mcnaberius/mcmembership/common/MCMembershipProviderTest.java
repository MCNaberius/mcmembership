package io.github.mcnaberius.mcmembership.common;

import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.api.model.Membership;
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
 * Verifies the provider's cache: expired memberships are never reported, and
 * {@link MCMembershipProvider#pruneExpired()} evicts only accounts that hold one.
 */
class MCMembershipProviderTest {

    private static final String PLAYER = "player";

    @Test
    @DisplayName("pruneExpired evicts expired accounts but keeps permanent ones cached")
    void pruneExpiredEvictsOnlyExpired() throws InterruptedException {
        CountingDatabase database = new CountingDatabase();
        // Account A expires shortly; account B never expires.
        String expiringUuid = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa";
        String permanentUuid = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb";
        database.put(expiringUuid, new Membership(PLAYER, expiringUuid, "vip",
                Instant.now().plusMillis(200), Instant.now()));
        database.put(permanentUuid, new Membership(PLAYER, permanentUuid, "vip",
                null, Instant.now()));

        MCMembershipProvider provider = new MCMembershipProvider(database);

        // Warm both accounts into the cache (one DB read each).
        provider.getAccountMemberships(PLAYER, expiringUuid).join();
        provider.getAccountMemberships(PLAYER, permanentUuid).join();
        assertEquals(1, database.callCount(expiringUuid));
        assertEquals(1, database.callCount(permanentUuid));

        // Second lookups are served from cache — no additional DB reads.
        provider.getAccountMemberships(PLAYER, expiringUuid).join();
        provider.getAccountMemberships(PLAYER, permanentUuid).join();
        assertEquals(1, database.callCount(expiringUuid));
        assertEquals(1, database.callCount(permanentUuid));

        // Let account A's membership lapse, then prune.
        Thread.sleep(300);
        provider.pruneExpired();

        // Expired account is re-read from the database; permanent one stays cached.
        provider.getAccountMemberships(PLAYER, expiringUuid).join();
        provider.getAccountMemberships(PLAYER, permanentUuid).join();
        assertEquals(2, database.callCount(expiringUuid));
        assertEquals(1, database.callCount(permanentUuid));
    }

    @Test
    @DisplayName("A cached membership stops being active the moment it expires, before any prune")
    void cachedMembershipExpires() throws InterruptedException {
        CountingDatabase database = new CountingDatabase();
        String uuid = "cccccccc-cccc-cccc-cccc-cccccccccccc";
        database.put(uuid, new Membership(PLAYER, uuid, "vip", Instant.now().plusMillis(1000), Instant.now()));
        MCMembershipProvider provider = new MCMembershipProvider(database);
        assertEquals(1, provider.getAccountMemberships(PLAYER, uuid).join().size());

        Thread.sleep(1100);

        assertEquals(List.of(), provider.getAccountMemberships(PLAYER, uuid).join());
        assertEquals(1, database.callCount(uuid), "the answer still comes from the cache");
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
