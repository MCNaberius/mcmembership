package io.github.mcnaberius.common.database.mysql;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.mcnaberius.common.database.jdbc.AbstractJdbcMembershipDatabase;
import io.github.mcnaberius.common.database.jdbc.SharedAccounts;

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
                SharedAccounts.create(stmt, dialect());
                stmt.execute(membershipsTableSql("DATETIME", " ON UPDATE CURRENT_TIMESTAMP"));
                stmt.execute(archivedTableSql("DATETIME"));
                stmt.execute("CREATE INDEX idx_memberships_account ON memberships (account_uuid)");
            } catch (SQLException e) {
                if (!e.getSQLState().equals("42S11")) { // Ignore index already exists
                    throw new RuntimeException("Failed to initialize MySQL schema", e);
                }
            }
        });
    }

    @Override
    protected SharedAccounts.Dialect dialect() {
        return SharedAccounts.Dialect.MYSQL;
    }

    @Override
    protected String upsertSql() {
        return "INSERT INTO memberships (account_type, account_uuid, type, ended_time) " +
               "VALUES (?, ?, ?, ?) " +
               "ON DUPLICATE KEY UPDATE ended_time = VALUES(ended_time)";
    }
}
