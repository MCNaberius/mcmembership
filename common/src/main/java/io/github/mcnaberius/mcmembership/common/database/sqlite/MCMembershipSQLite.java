package io.github.mcnaberius.mcmembership.common.database.sqlite;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.mcengine.mclibs.common.sql.SharedAccounts;
import io.github.mcnaberius.mcmembership.common.database.jdbc.AbstractJdbcMembershipDatabase;

import java.io.File;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * SQLite Database implementation for MCMembership.
 * <p>
 * SQLite has no timestamp type, so times are stored as
 * {@code yyyy-MM-dd HH:mm:ss} text in UTC, the form {@code CURRENT_TIMESTAMP} writes.
 * </p>
 */
public class MCMembershipSQLite extends AbstractJdbcMembershipDatabase {

    private static final DateTimeFormatter UTC_TEXT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneOffset.UTC);

    public MCMembershipSQLite(File databaseFile) {
        super(dataSource(databaseFile), SharedAccounts.SQLITE, "DATETIME", "");
    }

    private static HikariDataSource dataSource(File databaseFile) {
        // SQLite creates the file, but not the folder it is in.
        databaseFile.getAbsoluteFile().getParentFile().mkdirs();
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:sqlite:" + databaseFile.getAbsolutePath());
        config.setDriverClassName("org.sqlite.JDBC");
        config.setMaximumPoolSize(1);
        // SQLite checks foreign keys only on connections that ask for it.
        config.setConnectionInitSql("PRAGMA foreign_keys = ON");
        return new HikariDataSource(config);
    }

    @Override
    protected String upsertSql() {
        return "INSERT INTO memberships (account_type, account_uuid, title_id, ended_time, updated_at) " +
               "VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP) " +
               "ON CONFLICT(account_type, account_uuid, title_id) " +
               "DO UPDATE SET ended_time = excluded.ended_time, updated_at = CURRENT_TIMESTAMP";
    }

    @Override
    protected void writeEndedTime(PreparedStatement statement, int index, Instant endedTime) throws SQLException {
        statement.setString(index, endedTime != null ? UTC_TEXT.format(endedTime) : null);
    }

    @Override
    protected Instant readInstant(ResultSet row, String column) throws SQLException {
        String value = row.getString(column);
        if (value == null) {
            return null;
        }
        try {
            return UTC_TEXT.parse(value, Instant::from);
        } catch (DateTimeParseException e) {
            // Null would turn a timed membership into a permanent one.
            throw new SQLException("Unreadable " + column + " in memberships: " + value, e);
        }
    }
}
