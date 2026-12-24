package io.github.mcnaberius.mcmembership.common.database.jdbc;

import com.zaxxer.hikari.HikariDataSource;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.common.sql.SharedAccounts;
import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.api.model.Membership;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Optional;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Shared base for the SQL {@link IMembershipDatabase} backends — SQLite, MySQL,
 * and PostgreSQL.
 * <p>
 * The dialects read, list, and archive memberships with identical SQL against
 * identical tables, so that work and the table definitions live here once. An
 * account is added to the shared {@code accounts} table before its first
 * membership is written. A dialect supplies its {@link SharedAccounts}, its time
 * column type, its own upsert ({@link #upsertSql()}), and — only when it does not
 * store {@code ended_time} as a SQL timestamp — its own time-column conversion.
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
    private static final String ARCHIVE_ONE =
            "INSERT INTO archived_memberships (account_type, account_uuid, type, ended_time) "
                    + "SELECT account_type, account_uuid, type, ended_time FROM memberships "
                    + "WHERE account_type = ? AND account_uuid = ? AND type = ?";
    private static final String DELETE_ONE =
            "DELETE FROM memberships WHERE account_type = ? AND account_uuid = ? AND type = ?";

    private final HikariDataSource dataSource;

    private final SharedAccounts accounts;
    private final String timeType;
    private final String updatedAtSuffix;

    /**
     * @param dataSource      the pool the dialect configured for its driver
     * @param accounts        the shared {@code accounts} table in this dialect
     * @param timeType        the time column type
     * @param updatedAtSuffix appended to the {@code updated_at} definition, or empty
     */
    protected AbstractJdbcMembershipDatabase(HikariDataSource dataSource, SharedAccounts accounts,
                                             String timeType, String updatedAtSuffix) {
        this.dataSource = dataSource;
        this.accounts = accounts;
        this.timeType = timeType;
        this.updatedAtSuffix = updatedAtSuffix;
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            String accountColumns = "account_type " + accounts.typeColumn() + " NOT NULL DEFAULT 'player', "
                    + "account_uuid " + accounts.uuidColumn() + " NOT NULL, ";
            try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
                accounts.createTable(conn);
                stmt.execute("CREATE TABLE IF NOT EXISTS memberships (" + accountColumns
                        + "type VARCHAR(150) NOT NULL, "
                        + "ended_time " + timeType + " DEFAULT NULL, "
                        + "updated_at " + timeType + " NOT NULL DEFAULT CURRENT_TIMESTAMP" + updatedAtSuffix + ", "
                        + "PRIMARY KEY (account_type, account_uuid, type), "
                        + SharedAccounts.FOREIGN_KEY + ")");
                stmt.execute("CREATE TABLE IF NOT EXISTS archived_memberships (" + accountColumns
                        + "type VARCHAR(150) NOT NULL, "
                        + "ended_time " + timeType + " DEFAULT NULL, "
                        + "archived_at " + timeType + " DEFAULT CURRENT_TIMESTAMP, "
                        + SharedAccounts.FOREIGN_KEY + ")");
                createIndex(stmt);
            } catch (SQLException e) {
                throw new RuntimeException("Failed to create the membership tables", e);
            }
        });
    }

    /**
     * Creates the index over {@code account_uuid} when it is missing.
     *
     * @param statement a statement on an open connection
     * @throws SQLException when the statement fails
     */
    protected void createIndex(Statement statement) throws SQLException {
        statement.execute("CREATE INDEX IF NOT EXISTS idx_memberships_account ON memberships (account_uuid)");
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
     * Binds an {@code ended_time} value. Stored as a SQL timestamp in UTC by default.
     *
     * @param statement the statement being bound
     * @param index     the parameter index
     * @param endedTime the expiry, or {@code null} for a permanent membership
     * @throws SQLException when the driver refuses the value
     */
    protected void writeEndedTime(PreparedStatement statement, int index, Instant endedTime) throws SQLException {
        statement.setTimestamp(index, endedTime != null ? Timestamp.from(endedTime) : null, utc());
    }

    /**
     * Reads a time column. Read as a SQL timestamp in UTC by default.
     *
     * @param row    the current row
     * @param column the column name
     * @return the instant, or {@code null} when the column is null
     * @throws SQLException when the driver cannot read the column
     */
    protected Instant readInstant(ResultSet row, String column) throws SQLException {
        Timestamp value = row.getTimestamp(column, utc());
        return value != null ? value.toInstant() : null;
    }

    /** Without it, the driver writes and reads the wall clock of this machine. A calendar is not thread safe. */
    private static Calendar utc() {
        return Calendar.getInstance(TimeZone.getTimeZone("UTC"));
    }

    @Override
    public CompletableFuture<Void> close() {
        return CompletableFuture.runAsync(dataSource::close);
    }

    @Override
    public CompletableFuture<Membership> addOrUpdateMembership(String accountType, String accountUuid, String type, Instant endedTime) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = dataSource.getConnection()) {
                Account account = account(accountType, accountUuid);
                accounts.ensure(conn, account);
                try (PreparedStatement ps = conn.prepareStatement(upsertSql())) {
                    bindKey(ps, account, type);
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
                bindKey(ps, account(accountType, accountUuid), type);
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
                bindAccount(ps, account(accountType, accountUuid));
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
            Account account = account(accountType, accountUuid);
            try (Connection conn = dataSource.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    try (PreparedStatement archive = conn.prepareStatement(ARCHIVE_ONE)) {
                        bindKey(archive, account, type);
                        archive.executeUpdate();
                    }
                    try (PreparedStatement delete = conn.prepareStatement(DELETE_ONE)) {
                        bindKey(delete, account, type);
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

    private static Account account(String accountType, String accountUuid) {
        return new Account(accountType, UUID.fromString(accountUuid));
    }

    /**
     * Binds the account to parameters 1 and 2.
     */
    private void bindAccount(PreparedStatement statement, Account account) throws SQLException {
        statement.setString(1, account.type());
        accounts.bindUuid(statement, 2, account);
    }

    /**
     * Binds the three-part membership key to parameters 1–3.
     */
    private void bindKey(PreparedStatement statement, Account account, String type) throws SQLException {
        bindAccount(statement, account);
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
