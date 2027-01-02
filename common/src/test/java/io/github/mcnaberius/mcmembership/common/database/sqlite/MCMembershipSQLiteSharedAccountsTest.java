package io.github.mcnaberius.mcmembership.common.database.sqlite;

import io.github.mcengine.mclibs.api.log.LogActor;
import io.github.mcengine.mclibs.common.log.LogContext;
import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.MembershipReceipt;
import io.github.mcnaberius.mcmembership.api.model.ReceiptCount;
import io.github.mcnaberius.mcmembership.api.model.ReceiptFilter;
import io.github.mcnaberius.mcmembership.api.model.Title;
import io.github.mcnaberius.mcmembership.common.MembershipCache;
import io.github.mcnaberius.mcmembership.common.MembershipChanges;
import io.github.mcnaberius.mcmembership.common.MembershipHistory;
import io.github.mcnaberius.mcmembership.common.MembershipListener;
import io.github.mcnaberius.mcmembership.common.MembershipTerm;
import io.github.mcnaberius.mcmembership.common.Titles;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.TimeZone;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MCMembershipSQLiteSharedAccountsTest {

    @TempDir
    Path folder;

    private static final Title PREMIUM = new Title("p", "premium", "Premium", null, Instant.EPOCH);
    private static final Title VIP = new Title("v", "vip", "VIP", "dGV4", Instant.EPOCH);

    private MCMembershipSQLite db;

    @BeforeEach
    void open() {
        db = new MCMembershipSQLite(file().toFile());
        db.initialize().join();
        db.createTitle(PREMIUM).join();
        db.createTitle(VIP).join();
    }

    @AfterEach
    void close() {
        db.close().join();
    }

    private Path file() {
        return folder.resolve("mcmembership.db");
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite:" + file());
    }

    private int count(String sql, String accountType, String accountUuid) throws SQLException {
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, accountType);
            ps.setString(2, accountUuid);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    @Test
    void createsTheFolderOfTheFile() {
        Path file = folder.resolve("plugins/MCMembership/mcmembership.db");
        MCMembershipSQLite fresh = new MCMembershipSQLite(file.toFile());
        fresh.initialize().join();
        fresh.close().join();
        assertTrue(file.toFile().isFile());
    }

    @Test
    void grantingRegistersTheAccountOnce() throws Exception {
        String uuid = UUID.randomUUID().toString();
        Instant end = Instant.now().plus(1, ChronoUnit.DAYS);
        Membership granted = db.addOrUpdateMembership("clan", uuid, PREMIUM, end, "Alex").join();
        db.addOrUpdateMembership("clan", uuid, VIP, null, "Alex").join();

        assertEquals("premium", granted.type());
        assertEquals(2, db.getActiveMemberships("clan", uuid).join().size());
        assertEquals(1, count("SELECT COUNT(*) FROM accounts WHERE account_type = ? AND account_uuid = ?",
                "clan", uuid));
    }

    @Test
    void revokingKeepsTheAccount() throws Exception {
        String uuid = UUID.randomUUID().toString();
        db.addOrUpdateMembership("player", uuid, PREMIUM, null, "Alex").join();
        db.revokeMembership("player", uuid, PREMIUM).join();

        assertTrue(db.getMembership("player", uuid, "p").join().isEmpty());
        assertEquals(1, count("SELECT COUNT(*) FROM membership_history WHERE account_type = ? AND account_uuid = ?",
                "player", uuid));
        assertEquals(1, count("SELECT COUNT(*) FROM accounts WHERE account_type = ? AND account_uuid = ?",
                "player", uuid));
    }

    @Test
    void theHistoryKeepsTheEndTime() throws Exception {
        String uuid = UUID.randomUUID().toString();
        db.addOrUpdateMembership("player", uuid, PREMIUM, Instant.now().plus(1, ChronoUnit.DAYS), "Alex").join();
        String ended = text("SELECT ended_time FROM memberships");
        db.revokeMembership("player", uuid, PREMIUM).join();

        assertNotNull(ended);
        assertEquals(ended, text("SELECT ends_at FROM membership_history"));
    }

    @Test
    void theTimesAreTheSameInEveryTimeZone() {
        TimeZone before = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Bangkok"));
        MCMembershipSQLite bangkok = new MCMembershipSQLite(folder.resolve("bangkok.db").toFile());
        try {
            bangkok.initialize().join();
            bangkok.createTitle(PREMIUM).join();
            Instant end = Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
            Membership granted = bangkok.addOrUpdateMembership(
                    "player", UUID.randomUUID().toString(), PREMIUM, end, "Alex").join();

            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
            assertEquals(end, bangkok.getMembership("player", granted.accountUuid(), "p").join().orElseThrow().endedTime());
            assertTrue(Duration.between(granted.updatedAt(), Instant.now()).abs().toMinutes() < 1);
        } finally {
            bangkok.close().join();
            TimeZone.setDefault(before);
        }
    }

    @Test
    void anUnreadableEndIsNotPermanent() throws Exception {
        String uuid = UUID.randomUUID().toString();
        db.addOrUpdateMembership("player", uuid, PREMIUM, Instant.now(), "Alex").join();
        try (Connection c = connect(); Statement stmt = c.createStatement()) {
            stmt.executeUpdate("UPDATE memberships SET ended_time = 'soon'");
        }
        assertThrows(CompletionException.class, () -> db.getActiveMemberships("player", uuid).join());
    }

    @Test
    void aMalformedAccountIsRefused() {
        assertThrows(CompletionException.class,
                () -> db.addOrUpdateMembership("player", "not-a-uuid", PREMIUM, null, "Alex").join());
    }

    private String text(String sql) throws SQLException {
        try (Connection c = connect(); Statement stmt = c.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            rs.next();
            return rs.getString(1);
        }
    }

    @Test
    void everyTimeATitleIsReceivedIsKept() {
        String uuid = UUID.randomUUID().toString();
        Instant past = Instant.now().minusSeconds(60).truncatedTo(ChronoUnit.SECONDS);
        db.addOrUpdateMembership("player", uuid, VIP, past, null).join();
        db.expireMemberships(Instant.now()).join();
        db.addOrUpdateMembership("player", uuid, VIP, null, "Alex").join();
        db.addOrUpdateMembership("player", uuid, VIP, null, "Alex").join();
        db.revokeMembership("player", uuid, VIP).join();
        db.addOrUpdateMembership("player", uuid, PREMIUM, null, "Alex").join();
        db.addOrUpdateMembership("clan", uuid, VIP, null, "Alex").join();
        db.updateTitle(VIP, new Title("v", "gold", "Gold", null, VIP.createdAt())).join();

        List<MembershipReceipt> vip = db.getReceipts(new ReceiptFilter("player", uuid, "v", 10)).join();
        assertEquals(List.of("expired", "replaced", "revoked"), vip.stream().map(MembershipReceipt::endReason).sorted().toList());
        MembershipReceipt expired = vip.stream().filter(one -> "expired".equals(one.endReason())).findFirst().orElseThrow();
        assertEquals(past, expired.endedAt(), "it ended at its own end");
        assertNull(expired.givenBy());
        assertEquals("gold", expired.title());

        List<ReceiptCount> counts = db.countReceipts(new ReceiptFilter("player", uuid, null, 10)).join();
        assertEquals(List.of(3L, 1L), counts.stream().map(ReceiptCount::times).toList());
        assertTrue(!counts.getFirst().firstAt().isAfter(counts.getFirst().lastAt()));
        assertEquals(2, db.countReceipts(new ReceiptFilter(null, null, "v", 10)).join().size());
        assertEquals(1, db.getReceipts(new ReceiptFilter(null, null, null, 1)).join().size());
        assertNull(db.getReceipts(new ReceiptFilter("player", uuid, "p", 10)).join().getFirst().endedAt());
    }

    @Test
    void aTitleIsGivenByWhoeverTheThreadWorksFor() {
        Titles titles = new Titles(db, new MembershipCache(db));
        MembershipChanges changes = new MembershipChanges(db, new MembershipCache(db), titles, MembershipListener.NONE);
        String uuid = UUID.randomUUID().toString();
        LogContext.start(LogActor.player(UUID.randomUUID(), "Alex")).run(() -> changes.grant("player", uuid, "vip", null).join());

        assertEquals("Alex", new MembershipHistory(db, titles).receipts("player", uuid, "vip", 1).join().getFirst().givenBy());
        db.deleteTitle(PREMIUM).join();
        assertEquals(List.of(), new MembershipHistory(db, titles).counts("player", UUID.randomUUID().toString(), "", 5).join());
    }

    @Test
    void aRenamedTitleKeepsItsHoldersAndAHeldOneStays() {
        String uuid = UUID.randomUUID().toString();
        db.addOrUpdateMembership("player", uuid, VIP, null, "Alex").join();
        Title gold = new Title("v", "gold", "Gold", null, VIP.createdAt());

        assertTrue(db.updateTitle(VIP, gold).join());
        assertEquals("gold", db.getActiveMemberships("player", uuid).join().getFirst().type());
        assertEquals(1, db.getHolders(gold, 10).join().size());
        assertFalse(db.deleteTitle(gold).join());
        assertFalse(db.createTitle(new Title("x", "gold", "Other", null, Instant.EPOCH)).join());
        assertFalse(db.updateTitle(PREMIUM, new Title("p", "gold", "Premium", null, Instant.EPOCH)).join());
        assertTrue(db.revokeMembership("player", uuid, gold).join());
        assertFalse(db.revokeMembership("player", uuid, gold).join());
        assertTrue(db.deleteTitle(gold).join());
        assertEquals(List.of(PREMIUM), db.getTitles().join());
    }

    @Test
    void onlyEndedMembershipsExpireAndOnlyOnce() {
        String uuid = UUID.randomUUID().toString();
        db.addOrUpdateMembership("player", uuid, PREMIUM, Instant.now().minusSeconds(60), "Alex").join();
        db.addOrUpdateMembership("player", uuid, VIP, null, "Alex").join();

        assertEquals(List.of("premium"), db.expireMemberships(Instant.now()).join().stream().map(Membership::type).toList());
        assertEquals(List.of(), db.expireMemberships(Instant.now()).join());
        assertEquals(1, db.getActiveMemberships("player", uuid).join().size());
    }

    @Test
    void theTitleRulesRefuseWithAReason() {
        Titles titles = new Titles(db, new MembershipCache(db));

        assertEquals("zombie_slayer", titles.create("Zombie_Slayer", "", null).join().displayName());
        for (CompletableFuture<?> refused : List.of(titles.create("vip", "VIP", null), titles.create("no space", "", null),
                titles.create("ok", "", "not base64!"), titles.require("missing"), titles.rename("vip", "premium"))) {
            assertInstanceOf(IllegalArgumentException.class,
                    assertThrows(CompletionException.class, refused::join).getCause());
        }
        assertTrue(titles.knownNames().contains("zombie_slayer"));
        assertEquals("zombie_slayer", titles.findOrCreate("Zombie Slayer", "").join().displayName(), "the old one is kept");
        assertEquals("Pig Friend!", titles.findOrCreate("Pig Friend!", "").join().displayName());
        assertTrue(titles.knownNames().contains("pig_friend"));
    }

    @Test
    void aTitleIsFoundAsPeopleWriteIt() {
        Titles titles = new Titles(db, new MembershipCache(db));
        titles.create("zombie_slayer", "Zombie Slayer", null).join();
        titles.create("pig1", "Pig Friend!", null).join();
        titles.create("first", "Twin", null).join();
        titles.create("second", "Twin", null).join();

        for (String written : List.of("zombie_slayer", "Zombie Slayer", " zombie-slayer ")) {
            assertEquals("zombie_slayer", titles.require(written).join().name(), written);
        }
        assertEquals("pig1", titles.require("pig friend!").join().name());
        assertTrue(titles.find("Twin").join().isEmpty(), "two titles are called that");
        assertTrue(titles.find("").join().isEmpty());
    }

    @Test
    void aTermIsReadOrRefused() {
        assertEquals(Instant.EPOCH.plus(Duration.ofHours(36)), MembershipTerm.end("1d12h", Instant.EPOCH));
        assertNull(MembershipTerm.end("permanent", Instant.EPOCH));
        for (String bad : List.of("d", "3", "0d", "1d x", "-1d")) {
            assertThrows(IllegalArgumentException.class, () -> MembershipTerm.end(bad, Instant.EPOCH), bad);
        }
    }

    @Test
    void membershipsCannotReferenceAnUnregisteredAccount() throws Exception {
        String insert = "INSERT INTO memberships (account_type, account_uuid, title_id) VALUES ('player', '"
                + UUID.randomUUID() + "', 'p')";
        try (Connection c = connect(); Statement stmt = c.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
            assertThrows(SQLException.class, () -> stmt.executeUpdate(insert));
        }
    }
}
