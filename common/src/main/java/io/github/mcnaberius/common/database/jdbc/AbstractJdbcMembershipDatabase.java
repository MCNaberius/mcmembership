package io.github.mcnaberius.common.database.jdbc;

import com.zaxxer.hikari.HikariDataSource;
import io.github.mcnaberius.api.database.IMembershipDatabase;
import io.github.mcnaberius.api.model.Membership;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Shared base for the SQL {@link IMembershipDatabase} backends — SQLite, MySQL,
 * and PostgreSQL.
 * <p>
 * The three dialects read, list, and archive memberships with identical SQL
 * against identical {@code memberships} and {@code archived_memberships}
 * tables, so that work lives here once, and so do the table definitions, with
 * the account columns in the types of the shared {@code accounts} table they
 * reference. Before a membership is written, its account is inserted into
 * {@code accounts} if missing. A dialect supplies its {@link #dialect()}, its
 * own schema ({@link #initialize()}), its own upsert ({@link #upsertSql()}), and — only
 * when it does not store {@code ended_time} as a SQL timestamp — its own
 * time-column conversion.
 * </p>
 * <p>
 * Every call runs on the common fork-join pool through
 * {@link CompletableFuture}, never on the caller's thread.
 * </p>
 */
public abstract class AbstractJdbcMembershipDatabase implements IMembershipDatabase {

    private static final String SELECT_ONE =
            "SELECT * FROM memberships WHERE account_type = ? AND account_uuid = ? AND type = ?";
    private static final String SELECT_ACCOUNT =
            "SELECT * FROM memberships WHERE account_type = ? AND account_uuid = ?";
    private static final String SELECT_ENDED_TIME =
            "SELECT ended_time FROM memberships WHERE account_type = ? AND account_uuid = ? AND type = ?";
    private static final String INSERT_ARCHIVED =
            "INSERT INTO archived_memberships (account_type, account_uuid, type, ended_time) VALUES (?, ?, ?, ?)";
    private static final String DELETE_ONE =
            "DELETE FROM memberships WHERE account_type = ? AND account_uuid = ? AND type = ?";

    /**
     * The pooled connection source, configured by the dialect.
     */
    protected final HikariDataSource dataSource;

    /**
     * @param dataSource the pool the dialect configured for its driver
     */
    protected AbstractJdbcMembershipDatabase(HikariDataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * The dialect, which decides the shared {@code accounts} statement and the
     * account column types.
     *
     * @return the dialect
     */
    protected abstract SharedAccounts.Dialect dialect();

    /**
     * The {@code memberships} table, with the account columns in the shared
     * types and a foreign key to {@code accounts}.
     *
     * @param timeType        the dialect's time column type
     * @param updatedAtSuffix appended to the {@code updated_at} definition, or empty
     * @return the {@code CREATE TABLE IF NOT EXISTS} statement
     */
    protected final String membershipsTableSql(String timeType, String updatedAtSuffix) {
        return "CREATE TABLE IF NOT EXISTS memberships (" + dialect().accountColumns() + ", "
                + "type VARCHAR(150) NOT NULL, "
                + "ended_time " + timeType + " DEFAULT NULL, "
                + "updated_at " + timeType + " NOT NULL DEFAULT CURRENT_TIMESTAMP" + updatedAtSuffix + ", "
                + "PRIMARY KEY (account_type, account_uuid, type), "
                + SharedAccounts.FOREIGN_KEY + ")";
    }

    /**
     * The {@code archived_memberships} table, with the account columns in the
     * shared types and a foreign key to {@code accounts}.
     *
     * @param timeType the dialect's time column type
     * @return the {@code CREATE TABLE IF NOT EXISTS} statement
     */
    protected final String archivedTableSql(String timeType) {
        return "CREATE TABLE IF NOT EXISTS archived_memberships (" + dialect().accountColumns() + ", "
                + "type VARCHAR(150) NOT NULL, "
                + "ended_time " + timeType + " DEFAULT NULL, "
                + "archived_at " + timeType + " DEFAULT CURRENT_TIMESTAMP, "
                + SharedAccounts.FOREIGN_KEY + ")";
    }

    /**
     * The dialect's insert-or-update statement for one membership. Its four
     * parameters are, in order, {@code account_type}, {@code account_uuid},
     * {@code type}, and {@code ended_time}.
     *
     * @return the upsert SQL
     */
    protected abstract String upsertSql();

    /**
     * Binds an {@code ended_time} value. Stored as a SQL timestamp by default.
     *
     * @param statement the statement being bound
     * @param index     the parameter index
     * @param endedTime the expiry, or {@code null} for a permanent membership
     * @throws SQLException when the driver refuses the value
     */
    protected void writeEndedTime(PreparedStatement statement, int index, Instant endedTime) throws SQLException {
        statement.setTimestamp(index, endedTime != null ? Timestamp.from(endedTime) : null);
    }

    /**
     * Reads a time column. Read as a SQL timestamp by default.
     *
     * @param row    the current row
     * @param column the column name
     * @return the instant, or {@code null} when the column is null
     * @throws SQLException when the driver cannot read the column
     */
    protected Instant readInstant(ResultSet row, String column) throws SQLException {
        Timestamp value = row.getTimestamp(column);
        return value != null ? value.toInstant() : null;
    }

    /**
     * Reads {@code ended_time} exactly as stored, so archiving copies it
     * without a round trip through {@link Instant}. Read as a SQL timestamp by
     * default.
     *
     * @param row the row selected from {@code memberships}
     * @return the stored value, or {@code null}
     * @throws SQLException when the driver cannot read the column
     */
    protected Object readStoredEndedTime(ResultSet row) throws SQLException {
        return row.getTimestamp("ended_time");
    }

    /**
     * Binds a value read by {@link #readStoredEndedTime(ResultSet)} into the
     * archive insert. Bound as a SQL timestamp by default.
     *
     * @param statement the archive insert
     * @param index     the parameter index of {@code ended_time}
     * @param stored    the stored value, or {@code null}
     * @throws SQLException when the driver refuses the value
     */
    protected void writeStoredEndedTime(PreparedStatement statement, int index, Object stored) throws SQLException {
        statement.setTimestamp(index, (Timestamp) stored);
    }

    @Override
    public CompletableFuture<Void> close() {
        return CompletableFuture.runAsync(dataSource::close);
    }

    @Override
    public CompletableFuture<Membership> addOrUpdateMembership(String accountType, String accountUuid, String type, Instant endedTime) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = dataSource.getConnection()) {
                SharedAccounts.ensure(conn, dialect(), accountType, accountUuid);
                try (PreparedStatement ps = conn.prepareStatement(upsertSql())) {
                    bindKey(ps, accountType, accountUuid, type);
                    writeEndedTime(ps, 4, endedTime);
                    ps.executeUpdate();
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
            return getMembership(accountType, accountUuid, type).join().orElseThrow();
        });
    }

    @Override
    public CompletableFuture<Optional<Membership>> getMembership(String accountType, String accountUuid, String type) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(SELECT_ONE)) {
                bindKey(ps, accountType, accountUuid, type);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(readMembership(rs)) : Optional.<Membership>empty();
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
            try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(SELECT_ACCOUNT)) {
                ps.setString(1, accountType);
                ps.setString(2, accountUuid);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        memberships.add(readMembership(rs));
                    }
                }
                return memberships;
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }

    /**
     * Moves one membership into {@code archived_memberships} in a single
     * transaction: copy its row, then delete it. A membership that does not
     * exist is left alone.
     */
    @Override
    public CompletableFuture<Void> archiveMembership(String accountType, String accountUuid, String type) {
        return CompletableFuture.runAsync(() -> {
            try (Connection conn = dataSource.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    Object endedTime;
                    try (PreparedStatement select = conn.prepareStatement(SELECT_ENDED_TIME)) {
                        bindKey(select, accountType, accountUuid, type);
                        try (ResultSet rs = select.executeQuery()) {
                            if (!rs.next()) {
                                return; // Record not found, nothing to archive
                            }
                            endedTime = readStoredEndedTime(rs);
                        }
                    }

                    try (PreparedStatement insert = conn.prepareStatement(INSERT_ARCHIVED)) {
                        bindKey(insert, accountType, accountUuid, type);
                        writeStoredEndedTime(insert, 4, endedTime);
                        insert.executeUpdate();
                    }

                    try (PreparedStatement delete = conn.prepareStatement(DELETE_ONE)) {
                        bindKey(delete, accountType, accountUuid, type);
                        delete.executeUpdate();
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

    /**
     * Binds the three-part membership key to parameters 1–3.
     */
    private static void bindKey(PreparedStatement statement, String accountType, String accountUuid, String type)
            throws SQLException {
        statement.setString(1, accountType);
        statement.setString(2, accountUuid);
        statement.setString(3, type);
    }

    /**
     * Maps the current {@code memberships} row. A missing {@code updated_at}
     * reads as now.
     */
    private Membership readMembership(ResultSet row) throws SQLException {
        Instant updated = readInstant(row, "updated_at");
        return new Membership(
                row.getString("account_type"),
                row.getString("account_uuid"),
                row.getString("type"),
                readInstant(row, "ended_time"),
                updated != null ? updated : Instant.now());
    }
}
