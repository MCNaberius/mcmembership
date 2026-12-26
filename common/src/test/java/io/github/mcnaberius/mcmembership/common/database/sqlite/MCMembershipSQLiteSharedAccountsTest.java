package io.github.mcnaberius.mcmembership.common.database.sqlite;

import io.github.mcnaberius.mcmembership.api.model.Membership;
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
import java.util.UUID;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MCMembershipSQLiteSharedAccountsTest {

    @TempDir
    Path folder;

    private MCMembershipSQLite db;

    @BeforeEach
    void open() {
        db = new MCMembershipSQLite(file().toFile());
        db.initialize().join();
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
        Membership granted = db.addOrUpdateMembership("clan", uuid, "premium", end).join();
        db.addOrUpdateMembership("clan", uuid, "vip", null).join();

        assertEquals("premium", granted.type());
        assertEquals(2, db.getActiveMemberships("clan", uuid).join().size());
        assertEquals(1, count("SELECT COUNT(*) FROM accounts WHERE account_type = ? AND account_uuid = ?",
                "clan", uuid));
    }

    @Test
    void archivingKeepsTheAccount() throws Exception {
        String uuid = UUID.randomUUID().toString();
        db.addOrUpdateMembership("player", uuid, "premium", null).join();
        db.archiveMembership("player", uuid, "premium").join();

        assertTrue(db.getMembership("player", uuid, "premium").join().isEmpty());
        assertEquals(1, count("SELECT COUNT(*) FROM archived_memberships WHERE account_type = ? AND account_uuid = ?",
                "player", uuid));
        assertEquals(1, count("SELECT COUNT(*) FROM accounts WHERE account_type = ? AND account_uuid = ?",
                "player", uuid));
    }

    @Test
    void archivingCopiesTheEndTime() throws Exception {
        String uuid = UUID.randomUUID().toString();
        db.addOrUpdateMembership("player", uuid, "premium", Instant.now().plus(1, ChronoUnit.DAYS)).join();
        String ended = text("SELECT ended_time FROM memberships");
        db.archiveMembership("player", uuid, "premium").join();

        assertNotNull(ended);
        assertEquals(ended, text("SELECT ended_time FROM archived_memberships"));
    }

    @Test
    void theTimesAreTheSameInEveryTimeZone() {
        TimeZone before = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Bangkok"));
        MCMembershipSQLite bangkok = new MCMembershipSQLite(folder.resolve("bangkok.db").toFile());
        try {
            bangkok.initialize().join();
            Instant end = Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
            Membership granted = bangkok.addOrUpdateMembership(
                    "player", UUID.randomUUID().toString(), "premium", end).join();

            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
            assertEquals(end, bangkok.getMembership("player", granted.accountUuid(), "premium").join().orElseThrow().endedTime());
            assertTrue(Duration.between(granted.updatedAt(), Instant.now()).abs().toMinutes() < 1);
        } finally {
            bangkok.close().join();
            TimeZone.setDefault(before);
        }
    }

    @Test
    void anUnreadableEndIsNotPermanent() throws Exception {
        String uuid = UUID.randomUUID().toString();
        db.addOrUpdateMembership("player", uuid, "premium", Instant.now()).join();
        try (Connection c = connect(); Statement stmt = c.createStatement()) {
            stmt.executeUpdate("UPDATE memberships SET ended_time = 'soon'");
        }
        assertThrows(CompletionException.class, () -> db.getActiveMemberships("player", uuid).join());
    }

    @Test
    void aMalformedAccountIsRefused() {
        assertThrows(CompletionException.class,
                () -> db.addOrUpdateMembership("player", "not-a-uuid", "premium", null).join());
    }

    private String text(String sql) throws SQLException {
        try (Connection c = connect(); Statement stmt = c.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            rs.next();
            return rs.getString(1);
        }
    }

    @Test
    void membershipsCannotReferenceAnUnregisteredAccount() throws Exception {
        String insert = "INSERT INTO memberships (account_type, account_uuid, type) VALUES ('player', '"
                + UUID.randomUUID() + "', 'premium')";
        try (Connection c = connect(); Statement stmt = c.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
            assertThrows(SQLException.class, () -> stmt.executeUpdate(insert));
        }
    }
}
