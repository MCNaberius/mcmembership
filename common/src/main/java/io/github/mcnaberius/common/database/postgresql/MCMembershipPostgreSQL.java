package io.github.mcnaberius.common.database.postgresql;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.mcnaberius.common.database.jdbc.AbstractJdbcMembershipDatabase;
import io.github.mcnaberius.common.database.jdbc.SharedAccounts;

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
        // stringtype=unspecified lets the server type bound strings, so account_uuid
        // binds into the UUID columns of the shared accounts table like any other string.
        config.setJdbcUrl(String.format("jdbc:postgresql://%s:%d/%s?ssl=%b&stringtype=unspecified",
                host, port, database, useSsl));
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
                SharedAccounts.create(stmt, dialect());
                stmt.execute(membershipsTableSql("TIMESTAMP", ""));
                stmt.execute(archivedTableSql("TIMESTAMP"));
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_memberships_account ON memberships (account_uuid)");
            } catch (SQLException e) {
                throw new RuntimeException("Failed to initialize PostgreSQL schema", e);
            }
        });
    }

    @Override
    protected SharedAccounts.Dialect dialect() {
        return SharedAccounts.Dialect.POSTGRESQL;
    }

    @Override
    protected String upsertSql() {
        return "INSERT INTO memberships (account_type, account_uuid, type, ended_time, updated_at) " +
               "VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP) " +
               "ON CONFLICT (account_type, account_uuid, type) " +
               "DO UPDATE SET ended_time = EXCLUDED.ended_time, updated_at = CURRENT_TIMESTAMP";
    }
}
