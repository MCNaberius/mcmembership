package io.github.mcnaberius.common.database.sqlite;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.mcnaberius.common.database.jdbc.AbstractJdbcMembershipDatabase;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.util.Date;
import java.util.concurrent.CompletableFuture;

/**
 * SQLite Database implementation for MCMembership.
 * <p>
 * SQLite has no timestamp type, so times are stored as
 * {@code yyyy-MM-dd HH:mm:ss} text in the server's time zone.
 * </p>
 */
public class MCMembershipSQLite extends AbstractJdbcMembershipDatabase {

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    public MCMembershipSQLite(File databaseFile) {
        super(dataSource(databaseFile));
        initialize();
    }

    private static HikariDataSource dataSource(File databaseFile) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:sqlite:" + databaseFile.getAbsolutePath());
        config.setDriverClassName("org.sqlite.JDBC");
        config.setMaximumPoolSize(1);
        return new HikariDataSource(config);
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
                stmt.execute("PRAGMA foreign_keys = ON;");
                stmt.execute("CREATE TABLE IF NOT EXISTS memberships (" +
                        "account_type VARCHAR(100) NOT NULL DEFAULT 'player', " +
                        "account_uuid VARCHAR(36) NOT NULL, " +
                        "type VARCHAR(150) NOT NULL, " +
                        "ended_time DATETIME DEFAULT NULL, " +
                        "updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                        "PRIMARY KEY (account_type, account_uuid, type))");

                stmt.execute("CREATE TABLE IF NOT EXISTS archived_memberships (" +
                        "account_type VARCHAR(100) NOT NULL DEFAULT 'player', " +
                        "account_uuid VARCHAR(36) NOT NULL, " +
                        "type VARCHAR(150) NOT NULL, " +
                        "ended_time DATETIME DEFAULT NULL, " +
                        "archived_at DATETIME DEFAULT CURRENT_TIMESTAMP)");

                stmt.execute("CREATE INDEX IF NOT EXISTS idx_memberships_account ON memberships (account_uuid);");
            } catch (SQLException e) {
                throw new RuntimeException("Failed to initialize SQLite schema", e);
            }
        });
    }

    @Override
    protected String upsertSql() {
        return "INSERT INTO memberships (account_type, account_uuid, type, ended_time, updated_at) " +
               "VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP) " +
               "ON CONFLICT(account_type, account_uuid, type) " +
               "DO UPDATE SET ended_time = excluded.ended_time, updated_at = CURRENT_TIMESTAMP";
    }

    @Override
    protected void writeEndedTime(PreparedStatement statement, int index, Instant endedTime) throws SQLException {
        writeStoredEndedTime(statement, index, endedTime != null ? dateFormat.format(Date.from(endedTime)) : null);
    }

    @Override
    protected Instant readInstant(ResultSet row, String column) throws SQLException {
        String value = row.getString(column);
        if (value == null) {
            return null;
        }
        try {
            return dateFormat.parse(value).toInstant();
        } catch (ParseException e) {
            return null;
        }
    }

    @Override
    protected Object readStoredEndedTime(ResultSet row) throws SQLException {
        return row.getString("ended_time");
    }

    @Override
    protected void writeStoredEndedTime(PreparedStatement statement, int index, Object stored) throws SQLException {
        if (stored != null) {
            statement.setString(index, (String) stored);
        } else {
            statement.setNull(index, Types.VARCHAR);
        }
    }
}
