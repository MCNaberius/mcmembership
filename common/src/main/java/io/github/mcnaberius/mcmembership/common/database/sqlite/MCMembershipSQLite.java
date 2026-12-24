package io.github.mcnaberius.mcmembership.common.database.sqlite;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.mcengine.mclibs.common.sql.SharedAccounts;
import io.github.mcnaberius.mcmembership.common.database.jdbc.AbstractJdbcMembershipDatabase;

import java.io.File;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.util.Date;
import java.util.TimeZone;

/**
 * SQLite Database implementation for MCMembership.
 * <p>
 * SQLite has no timestamp type, so times are stored as
 * {@code yyyy-MM-dd HH:mm:ss} text: {@code ended_time} in the server's time zone,
 * and {@code updated_at} in UTC because {@code CURRENT_TIMESTAMP} writes it.
 * </p>
 */
public class MCMembershipSQLite extends AbstractJdbcMembershipDatabase {

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    private final SimpleDateFormat utcFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    public MCMembershipSQLite(File databaseFile) {
        super(dataSource(databaseFile), SharedAccounts.SQLITE, "DATETIME", "");
        utcFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
    }

    private static HikariDataSource dataSource(File databaseFile) {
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
        return "INSERT INTO memberships (account_type, account_uuid, type, ended_time, updated_at) " +
               "VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP) " +
               "ON CONFLICT(account_type, account_uuid, type) " +
               "DO UPDATE SET ended_time = excluded.ended_time, updated_at = CURRENT_TIMESTAMP";
    }

    @Override
    protected void writeEndedTime(PreparedStatement statement, int index, Instant endedTime) throws SQLException {
        statement.setString(index, endedTime != null ? dateFormat.format(Date.from(endedTime)) : null);
    }

    @Override
    protected Instant readInstant(ResultSet row, String column) throws SQLException {
        String value = row.getString(column);
        if (value == null) {
            return null;
        }
        try {
            return ("updated_at".equals(column) ? utcFormat : dateFormat).parse(value).toInstant();
        } catch (ParseException e) {
            return null;
        }
    }
}
