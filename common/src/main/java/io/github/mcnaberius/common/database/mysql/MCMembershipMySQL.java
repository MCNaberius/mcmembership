package io.github.mcnaberius.common.database.mysql;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.mcnaberius.common.database.jdbc.AbstractJdbcMembershipDatabase;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.CompletableFuture;

/**
 * MySQL Database implementation for MCMembership.
 */
public class MCMembershipMySQL extends AbstractJdbcMembershipDatabase {

    public MCMembershipMySQL(String host, int port, String database, String username, String password, boolean useSsl) {
        super(dataSource(host, port, database, username, password, useSsl));
        initialize();
    }

    private static HikariDataSource dataSource(String host, int port, String database, String username,
                                               String password, boolean useSsl) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(String.format("jdbc:mysql://%s:%d/%s?useSSL=%b", host, port, database, useSsl));
        config.setUsername(username);
        config.setPassword(password);
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        config.setMaximumPoolSize(10);
        return new HikariDataSource(config);
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
                stmt.execute("CREATE TABLE IF NOT EXISTS memberships (" +
                        "account_type VARCHAR(100) NOT NULL DEFAULT 'player', " +
                        "account_uuid VARCHAR(36) NOT NULL, " +
                        "type VARCHAR(150) NOT NULL, " +
                        "ended_time DATETIME DEFAULT NULL, " +
                        "updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, " +
                        "PRIMARY KEY (account_type, account_uuid, type))");

                stmt.execute("CREATE TABLE IF NOT EXISTS archived_memberships (" +
                        "account_type VARCHAR(100) NOT NULL DEFAULT 'player', " +
                        "account_uuid VARCHAR(36) NOT NULL, " +
                        "type VARCHAR(150) NOT NULL, " +
                        "ended_time DATETIME DEFAULT NULL, " +
                        "archived_at DATETIME DEFAULT CURRENT_TIMESTAMP)");

                stmt.execute("CREATE INDEX idx_memberships_account ON memberships (account_uuid)");
            } catch (SQLException e) {
                if (!e.getSQLState().equals("42S11")) { // Ignore index already exists
                    throw new RuntimeException("Failed to initialize MySQL schema", e);
                }
            }
        });
    }

    @Override
    protected String upsertSql() {
        return "INSERT INTO memberships (account_type, account_uuid, type, ended_time) " +
               "VALUES (?, ?, ?, ?) " +
               "ON DUPLICATE KEY UPDATE ended_time = VALUES(ended_time)";
    }
}
