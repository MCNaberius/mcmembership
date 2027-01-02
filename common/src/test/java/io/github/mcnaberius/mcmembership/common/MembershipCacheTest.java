package io.github.mcnaberius.mcmembership.common;

import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.MembershipReceipt;
import io.github.mcnaberius.mcmembership.api.model.ReceiptCount;
import io.github.mcnaberius.mcmembership.api.model.ReceiptFilter;
import io.github.mcnaberius.mcmembership.api.model.Title;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the cache: expired memberships are never reported, and old, overtaken or failed
 * reads are not used again.
 */
class MembershipCacheTest {

    private static final String PLAYER = "player";

    @Test
    @DisplayName("An answer older than a minute is read again, so a change of another server shows")
    void anOldAnswerIsReadAgain() {
        CountingDatabase database = new CountingDatabase();
        MovingClock clock = new MovingClock();
        MembershipCache cache = new MembershipCache(database, clock);
        String uuid = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa";
        assertEquals(List.of(), cache.get(PLAYER, uuid).join());
        database.put(uuid, new Membership(PLAYER, uuid, "id", "vip", null, Instant.now()));

        clock.now = clock.now.plusSeconds(59);
        cache.prune();
        assertEquals(List.of(), cache.get(PLAYER, uuid).join());
        clock.now = clock.now.plusSeconds(2);

        assertEquals(1, cache.get(PLAYER, uuid).join().size());
        assertEquals(2, database.callCount(uuid));
    }

    @Test
    @DisplayName("A read under way while its account is invalidated is not used again")
    void anOvertakenReadIsForgotten() {
        List<CompletableFuture<List<Membership>>> reads = new ArrayList<>();
        MembershipCache cache = new MembershipCache(new CountingDatabase() {
            @Override
            public CompletableFuture<List<Membership>> getActiveMemberships(String accountType, String accountUuid) {
                reads.add(new CompletableFuture<>());
                return reads.getLast();
            }
        });
        String uuid = "eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee";
        cache.get(PLAYER, uuid);
        cache.invalidate(PLAYER, uuid);
        reads.getFirst().complete(List.of());
        cache.get(PLAYER, uuid);
        assertEquals(2, reads.size());

        reads.getLast().completeExceptionally(new IllegalStateException("database down"));
        cache.get(PLAYER, uuid);
        assertEquals(3, reads.size(), "a failed read is not kept");
    }

    @Test
    @DisplayName("finish waits for a write under way")
    void finishWaits() {
        CompletableFuture<Boolean> write = new CompletableFuture<>();
        CountingDatabase database = new CountingDatabase() {
            @Override
            public CompletableFuture<Boolean> revokeMembership(String accountType, String accountUuid, Title title) {
                return write;
            }
        };
        MembershipChanges changes = new MembershipChanges(database, new MembershipCache(database),
                new Titles(database, new MembershipCache(database)), MembershipListener.NONE);
        changes.revoke(PLAYER, "ffffffff-ffff-ffff-ffff-ffffffffffff", "vip");

        CompletableFuture<Void> finished = changes.finish();
        assertFalse(finished.isDone());
        write.complete(true);
        assertTrue(finished.isDone());
        assertTrue(changes.finish().isDone());
    }

    @Test
    @DisplayName("A cached membership stops being active the moment it expires, before any prune")
    void cachedMembershipExpires() throws InterruptedException {
        CountingDatabase database = new CountingDatabase();
        String uuid = "cccccccc-cccc-cccc-cccc-cccccccccccc";
        database.put(uuid, new Membership(PLAYER, uuid, "id", "vip", Instant.now().plusMillis(1000), Instant.now()));
        MembershipCache cache = new MembershipCache(database);
        assertEquals(1, cache.get(PLAYER, uuid).join().size());

        Thread.sleep(1100);

        assertEquals(List.of(), cache.get(PLAYER, uuid).join());
        assertEquals(1, database.callCount(uuid), "the answer still comes from the cache");
    }

    @Test
    @DisplayName("Grant and revoke drop the account from the cache")
    void changesInvalidate() {
        CountingDatabase database = new CountingDatabase() {
            @Override
            public CompletableFuture<Membership> addOrUpdateMembership(String accountType, String accountUuid,
                                                                       Title title, Instant endedTime,
                                                                       String givenBy) {
                return CompletableFuture.completedFuture(new Membership(
                        accountType, accountUuid, title.id(), title.name(), endedTime, Instant.now()));
            }

            @Override
            public CompletableFuture<Boolean> revokeMembership(String accountType, String accountUuid, Title title) {
                return CompletableFuture.completedFuture(true);
            }
        };
        String uuid = "dddddddd-dddd-dddd-dddd-dddddddddddd";
        MembershipCache cache = new MembershipCache(database);
        MembershipChanges changes = new MembershipChanges(database, cache, new Titles(database, cache),
                MembershipListener.NONE);

        cache.get(PLAYER, uuid).join();
        changes.grant(PLAYER, uuid, "vip", null).join();
        cache.get(PLAYER, uuid).join();
        changes.revoke(PLAYER, uuid, "vip").join();
        cache.get(PLAYER, uuid).join();

        assertEquals(3, database.callCount(uuid));
    }

    /**
     * Minimal {@link IMembershipDatabase} that serves preset memberships and
     * counts how many times each account is read.
     */
    private static class CountingDatabase implements IMembershipDatabase {

        private final Map<String, Membership> data = new ConcurrentHashMap<>();
        private final Map<String, Integer> calls = new ConcurrentHashMap<>();

        void put(String accountUuid, Membership membership) {
            data.put(accountUuid, membership);
        }

        int callCount(String accountUuid) {
            return calls.getOrDefault(accountUuid, 0);
        }

        @Override
        public CompletableFuture<List<MembershipReceipt>> getReceipts(ReceiptFilter filter) {
            throw new UnsupportedOperationException();
        }

        @Override
        public CompletableFuture<List<ReceiptCount>> countReceipts(ReceiptFilter filter) {
            throw new UnsupportedOperationException();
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
        public CompletableFuture<List<Title>> getTitles() {
            return CompletableFuture.completedFuture(List.of(new Title("id", "vip", "VIP", null, Instant.EPOCH)));
        }

        @Override
        public CompletableFuture<Membership> addOrUpdateMembership(String accountType, String accountUuid, Title title, Instant endedTime,
                                                                       String givenBy) {
            throw new UnsupportedOperationException();
        }

        @Override
        public CompletableFuture<Optional<Membership>> getMembership(String accountType, String accountUuid, String titleId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public CompletableFuture<Boolean> revokeMembership(String accountType, String accountUuid, Title title) {
            throw new UnsupportedOperationException();
        }

        @Override
        public CompletableFuture<List<Membership>> expireMemberships(Instant now) {
            throw new UnsupportedOperationException();
        }

        @Override
        public CompletableFuture<Boolean> createTitle(Title title) {
            throw new UnsupportedOperationException();
        }

        @Override
        public CompletableFuture<Boolean> updateTitle(Title before, Title after) {
            throw new UnsupportedOperationException();
        }

        @Override
        public CompletableFuture<Boolean> deleteTitle(Title title) {
            throw new UnsupportedOperationException();
        }

        @Override
        public CompletableFuture<List<Membership>> getHolders(Title title, int limit) {
            throw new UnsupportedOperationException();
        }
    }

    private static final class MovingClock extends Clock {

        private Instant now = Instant.now();

        @Override
        public Instant instant() {
            return this.now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
