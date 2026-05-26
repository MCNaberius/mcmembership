package io.github.mcnaberius.common.database.postgresql;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.mcnaberius.api.database.IMembershipDatabase;
import io.github.mcnaberius.api.model.Membership;

import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * PostgreSQL Database implementation for MCMembership.
 */
public class MCMembershipPostgreSQL implements IMembershipDatabase {

    private final HikariDataSource dataSource;

    public MCMembershipPostgreSQL(String host, int port, String database, String username, String password, boolean useSsl) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(String.format("jdbc:postgresql://%s:%d/%s?ssl=%b", host, port, database, useSsl));
        config.setUsername(username);
        config.setPassword(password);
        config.setDriverClassName("org.postgresql.Driver");
        config.setMaximumPoolSize(10);
        this.dataSource = new HikariDataSource(config);
        initialize();
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
                stmt.execute("CREATE TABLE IF NOT EXISTS memberships (" +
                        "account_type VARCHAR(100) NOT NULL DEFAULT 'player', " +
                        "account_uuid VARCHAR(36) NOT NULL, " +
                        "type VARCHAR(150) NOT NULL, " +
                        "ended_time TIMESTAMP DEFAULT NULL, " +
                        "updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                        "PRIMARY KEY (account_type, account_uuid, type))");

                stmt.execute("CREATE TABLE IF NOT EXISTS archived_memberships (" +
                        "account_type VARCHAR(100) NOT NULL DEFAULT 'player', " +
                        "account_uuid VARCHAR(36) NOT NULL, " +
                        "type VARCHAR(150) NOT NULL, " +
                        "ended_time TIMESTAMP DEFAULT NULL, " +
                        "archived_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

                stmt.execute("CREATE INDEX IF NOT EXISTS idx_memberships_account ON memberships (account_uuid)");
            } catch (SQLException e) {
                throw new RuntimeException("Failed to initialize PostgreSQL schema", e);
            }
        });
    }

    @Override
    public CompletableFuture<Void> close() {
        return CompletableFuture.runAsync(dataSource::close);
    }

    @Override
    public CompletableFuture<Membership> addOrUpdateMembership(String accountType, String accountUuid, String type, Instant endedTime) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "INSERT INTO memberships (account_type, account_uuid, type, ended_time, updated_at) " +
                         "VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP) " +
                         "ON CONFLICT (account_type, account_uuid, type) " +
                         "DO UPDATE SET ended_time = EXCLUDED.ended_time, updated_at = CURRENT_TIMESTAMP";
            try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, accountType);
                ps.setString(2, accountUuid);
                ps.setString(3, type);
                ps.setTimestamp(4, endedTime != null ? Timestamp.from(endedTime) : null);
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
            return getMembership(accountType, accountUuid, type).join().orElseThrow();
        });
    }

    @Override
    public CompletableFuture<Optional<Membership>> getMembership(String accountType, String accountUuid, String type) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT * FROM memberships WHERE account_type = ? AND account_uuid = ? AND type = ?";
            try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, accountType);
                ps.setString(2, accountUuid);
                ps.setString(3, type);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        Timestamp ended = rs.getTimestamp("ended_time");
                        Timestamp updated = rs.getTimestamp("updated_at");
                        return Optional.of(new Membership(
                                rs.getString("account_type"),
                                rs.getString("account_uuid"),
                                rs.getString("type"),
                                ended != null ? ended.toInstant() : null,
                                updated != null ? updated.toInstant() : Instant.now()
                        ));
                    }
                    return Optional.empty();
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Override
    public CompletableFuture<List<Membership>> getActiveMemberships(String accountType, String accountUuid) {
        return CompletableFuture.supplyAsync(() -> {
            List<Membership> memberships = new ArrayList<>();
            String sql = "SELECT * FROM memberships WHERE account_type = ? AND account_uuid = ?";
            try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, accountType);
                ps.setString(2, accountUuid);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Timestamp ended = rs.getTimestamp("ended_time");
                        Timestamp updated = rs.getTimestamp("updated_at");
                        memberships.add(new Membership(
                                rs.getString("account_type"),
                                rs.getString("account_uuid"),
                                rs.getString("type"),
                                ended != null ? ended.toInstant() : null,
                                updated != null ? updated.toInstant() : Instant.now()
                        ));
                    }
                }
                return memberships;
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Override
    public CompletableFuture<Void> archiveMembership(String accountType, String accountUuid, String type) {
        return CompletableFuture.runAsync(() -> {
            String selectSql = "SELECT ended_time FROM memberships WHERE account_type = ? AND account_uuid = ? AND type = ?";
            String insertSql = "INSERT INTO archived_memberships (account_type, account_uuid, type, ended_time) VALUES (?, ?, ?, ?)";
            String deleteSql = "DELETE FROM memberships WHERE account_type = ? AND account_uuid = ? AND type = ?";

            try (Connection conn = dataSource.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    Timestamp endedTime = null;
                    try (PreparedStatement psSelect = conn.prepareStatement(selectSql)) {
                        psSelect.setString(1, accountType);
                        psSelect.setString(2, accountUuid);
                        psSelect.setString(3, type);
                        try (ResultSet rs = psSelect.executeQuery()) {
                            if (rs.next()) {
                                endedTime = rs.getTimestamp("ended_time");
                            } else {
                                return;
                            }
                        }
                    }

                    try (PreparedStatement psInsert = conn.prepareStatement(insertSql)) {
                        psInsert.setString(1, accountType);
                        psInsert.setString(2, accountUuid);
                        psInsert.setString(3, type);
                        psInsert.setTimestamp(4, endedTime);
                        psInsert.executeUpdate();
                    }

                    try (PreparedStatement psDelete = conn.prepareStatement(deleteSql)) {
                        psDelete.setString(1, accountType);
                        psDelete.setString(2, accountUuid);
                        psDelete.setString(3, type);
                        psDelete.executeUpdate();
                    }

                    conn.commit();
                } catch (SQLException ex) {
                    conn.rollback();
                    throw ex;
                } finally {
                    conn.setAutoCommit(true);
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }
}
