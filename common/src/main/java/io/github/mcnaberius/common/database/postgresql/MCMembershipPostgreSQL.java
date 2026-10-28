package io.github.mcnaberius.common.database.postgresql;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.mcnaberius.common.database.jdbc.AbstractJdbcMembershipDatabase;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.CompletableFuture;

/**
 * PostgreSQL Database implementation for MCMembership.
 */
public class MCMembershipPostgreSQL extends AbstractJdbcMembershipDatabase {

    public MCMembershipPostgreSQL(String host, int port, String database, String username, String password, boolean useSsl) {
        super(dataSource(host, port, database, username, password, useSsl));
        initialize();
    }

    private static HikariDataSource dataSource(String host, int port, String database, String username,
                                               String password, boolean useSsl) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(String.format("jdbc:postgresql://%s:%d/%s?ssl=%b", host, port, database, useSsl));
        config.setUsername(username);
        config.setPassword(password);
        config.setDriverClassName("org.postgresql.Driver");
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
    protected String upsertSql() {
        return "INSERT INTO memberships (account_type, account_uuid, type, ended_time, updated_at) " +
               "VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP) " +
               "ON CONFLICT (account_type, account_uuid, type) " +
               "DO UPDATE SET ended_time = EXCLUDED.ended_time, updated_at = CURRENT_TIMESTAMP";
    }
}
