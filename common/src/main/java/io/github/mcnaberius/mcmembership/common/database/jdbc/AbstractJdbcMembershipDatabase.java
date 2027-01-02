package io.github.mcnaberius.mcmembership.common.database.jdbc;

import com.zaxxer.hikari.HikariDataSource;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.common.sql.SharedAccounts;
import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.MembershipReceipt;
import io.github.mcnaberius.mcmembership.api.model.ReceiptCount;
import io.github.mcnaberius.mcmembership.api.model.ReceiptFilter;
import io.github.mcnaberius.mcmembership.api.model.Title;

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
 * The dialects read, list, and end memberships with identical SQL against
 * identical tables, so that work and the table definitions live here once. An
 * account is added to the shared {@code accounts} table before its first
 * membership is written. A dialect supplies its {@link SharedAccounts}, its time
 * column type, its own upsert ({@link #upsertSql()}), and — only when it does not
 * store times as SQL timestamps — its own time-column conversion.
 * </p>
 * <p>
 * Every call runs on the common fork-join pool through
 * {@link CompletableFuture}, never on the caller's thread.
 * </p>
 */
public abstract class AbstractJdbcMembershipDatabase implements IMembershipDatabase {

    private static final String SELECT =
            "SELECT m.account_type, m.account_uuid, m.title_id, t.name AS type, m.ended_time, m.updated_at "
                    + "FROM memberships m JOIN membership_titles t ON t.id = m.title_id WHERE ";
    private static final String KEY = "account_type = ? AND account_uuid = ? AND title_id = ?";
    private static final String SELECT_ONE = SELECT + "m.account_type = ? AND m.account_uuid = ? AND m.title_id = ?";
    private static final String SELECT_ACCOUNT = SELECT + "m.account_type = ? AND m.account_uuid = ?";
    private static final String SELECT_HOLDERS =
            SELECT + "m.title_id = ? AND (m.ended_time IS NULL OR m.ended_time > ?) ORDER BY m.account_uuid";
    private static final String ENDED = " AND ended_time IS NOT NULL AND ended_time <= ?";
    /** How many ended memberships one call takes away. The rest waits for the next one. */
    private static final int EXPIRE_BATCH = 500;

    private final HikariDataSource dataSource;

    private final SharedAccounts accounts;
    private final ReceiptTable receipts;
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
        this.receipts = new ReceiptTable(this, accounts);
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
                stmt.execute("CREATE TABLE IF NOT EXISTS membership_titles ("
                        + "id VARCHAR(36) NOT NULL PRIMARY KEY, "
                        + "name VARCHAR(50) NOT NULL UNIQUE, "
                        + "display_name VARCHAR(64) NOT NULL, "
                        + "texture TEXT, "
                        + "created_at " + timeType + " NOT NULL)");
                stmt.execute("CREATE TABLE IF NOT EXISTS memberships (" + accountColumns
                        + "title_id VARCHAR(36) NOT NULL, "
                        + "ended_time " + timeType + " DEFAULT NULL, "
                        + "updated_at " + timeType + " NOT NULL DEFAULT CURRENT_TIMESTAMP" + updatedAtSuffix + ", "
                        + "PRIMARY KEY (account_type, account_uuid, title_id), "
                        + SharedAccounts.FOREIGN_KEY + ")");
                receipts.create(stmt, timeType);
                createIndex(stmt, "idx_memberships_account", "memberships (account_uuid)");
                createIndex(stmt, "idx_membership_history_account", "membership_history (account_uuid, title_id)");
                createIndex(stmt, "idx_membership_history_title", "membership_history (title_id)");
            } catch (SQLException e) {
                throw new RuntimeException("Failed to create the membership tables", e);
            }
        });
    }

    /**
     * Creates an index when it is missing.
     *
     * @param statement a statement on an open connection
     * @param name      the name of the index
     * @param columns   the table with the columns in parentheses
     * @throws SQLException when the statement fails
     */
    protected void createIndex(Statement statement, String name, String columns) throws SQLException {
        statement.execute("CREATE INDEX IF NOT EXISTS " + name + " ON " + columns);
    }

    /**
     * The dialect's insert-or-update statement for one membership. Its four
     * parameters are, in order, {@code account_type}, {@code account_uuid},
     * {@code title_id}, and {@code ended_time}.
     *
     * @return the upsert SQL
     */
    protected abstract String upsertSql();

    /**
     * Binds a time. Stored as a SQL timestamp in UTC by default.
     *
     * @param statement the statement being bound
     * @param index     the parameter index
     * @param time      the time, or {@code null}
     * @throws SQLException when the driver refuses the value
     */
    protected void writeTime(PreparedStatement statement, int index, Instant time) throws SQLException {
        statement.setTimestamp(index, time != null ? Timestamp.from(time) : null, utc());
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
    public CompletableFuture<Membership> addOrUpdateMembership(String accountType, String accountUuid, Title title,
                                                               Instant endedTime, String givenBy) {
        return supply(conn -> {
            Account account = account(accountType, accountUuid);
            accounts.ensure(conn, account);
            inTransaction(conn, () -> {
                // First, because it locks the row: of two servers that give it at once, the second sees the first.
                try (PreparedStatement ps = conn.prepareStatement(upsertSql())) {
                    bindKey(ps, account, title.id());
                    writeTime(ps, 4, endedTime);
                    ps.executeUpdate();
                }
                receipts.add(conn, account, title, endedTime, givenBy);
                return true;
            });
            return read(conn, account, title.id()).orElseThrow();
        });
    }

    @Override
    public CompletableFuture<Optional<Membership>> getMembership(String accountType, String accountUuid, String titleId) {
        return supply(conn -> read(conn, account(accountType, accountUuid), titleId));
    }

    @Override
    public CompletableFuture<List<Membership>> getActiveMemberships(String accountType, String accountUuid) {
        return supply(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(SELECT_ACCOUNT)) {
                bindAccount(ps, account(accountType, accountUuid));
                return readAll(ps);
            }
        });
    }

    @Override
    public CompletableFuture<List<Membership>> getHolders(Title title, int limit) {
        return supply(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(SELECT_HOLDERS)) {
                ps.setString(1, title.id());
                writeTime(ps, 2, Instant.now());
                ps.setMaxRows(limit);
                return readAll(ps);
            }
        });
    }

    @Override
    public CompletableFuture<List<MembershipReceipt>> getReceipts(ReceiptFilter filter) {
        return supply(conn -> receipts.receipts(conn, filter));
    }

    @Override
    public CompletableFuture<List<ReceiptCount>> countReceipts(ReceiptFilter filter) {
        return supply(conn -> receipts.counts(conn, filter));
    }

    @Override
    public CompletableFuture<Boolean> revokeMembership(String accountType, String accountUuid, Title title) {
        return supply(conn -> inTransaction(conn, () -> end(conn, account(accountType, accountUuid), title.id(), null)));
    }

    @Override
    public CompletableFuture<List<Membership>> expireMemberships(Instant now) {
        return supply(conn -> {
            List<Membership> ended;
            try (PreparedStatement ps = conn.prepareStatement(
                    SELECT + "m.ended_time IS NOT NULL AND m.ended_time <= ?")) {
                writeTime(ps, 1, now);
                ps.setMaxRows(EXPIRE_BATCH);
                ended = readAll(ps);
            }
            List<Membership> taken = new ArrayList<>();
            for (Membership membership : ended) {
                Account account = account(membership.accountType(), membership.accountUuid());
                if (inTransaction(conn, () -> end(conn, account, membership.titleId(), now))) {
                    taken.add(membership);
                }
            }
            return taken;
        });
    }

    @Override
    public CompletableFuture<List<Title>> getTitles() {
        return supply(conn -> {
            List<Title> titles = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM membership_titles ORDER BY name");
                 ResultSet row = ps.executeQuery()) {
                while (row.next()) {
                    titles.add(new Title(row.getString("id"), row.getString("name"), row.getString("display_name"),
                            row.getString("texture"), readInstant(row, "created_at")));
                }
            }
            return titles;
        });
    }

    @Override
    public CompletableFuture<Boolean> createTitle(Title title) {
        return supply(conn -> unlessNameTaken(conn, title, () -> {
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO membership_titles (id, name, display_name, texture, created_at) VALUES (?, ?, ?, ?, ?)")) {
                ps.setString(1, title.id());
                ps.setString(2, title.name());
                ps.setString(3, title.displayName());
                ps.setString(4, title.texture());
                writeTime(ps, 5, title.createdAt());
                return ps.executeUpdate() == 1;
            }
        }));
    }

    @Override
    public CompletableFuture<Boolean> updateTitle(Title before, Title after) {
        return supply(conn -> unlessNameTaken(conn, after, () -> {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE membership_titles SET name = ?, display_name = ?, texture = ? WHERE id = ?")) {
                ps.setString(1, after.name());
                ps.setString(2, after.displayName());
                ps.setString(3, after.texture());
                ps.setString(4, after.id());
                return ps.executeUpdate() == 1;
            }
        }));
    }

    @Override
    public CompletableFuture<Boolean> deleteTitle(Title title) {
        return supply(conn -> inTransaction(conn, () -> {
            try (PreparedStatement held = conn.prepareStatement(SELECT_HOLDERS)) {
                held.setString(1, title.id());
                writeTime(held, 2, Instant.now());
                held.setMaxRows(1);
                if (!readAll(held).isEmpty()) {
                    return false;
                }
            }
            receipts.expire(conn, title.id(), Instant.now());
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM memberships WHERE title_id = ?")) {
                ps.setString(1, title.id());
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM membership_titles WHERE id = ?")) {
                ps.setString(1, title.id());
                return ps.executeUpdate() == 1;
            }
        }));
    }

    /**
     * Deletes one membership and ends its time in the history. With {@code endedBy}, only one that ended by then.
     *
     * @return whether this call deleted it
     */
    private boolean end(Connection conn, Account account, String titleId, Instant endedBy) throws SQLException {
        String where = KEY + (endedBy == null ? "" : ENDED);
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM memberships WHERE " + where)) {
            bindKey(ps, account, titleId);
            if (endedBy != null) {
                writeTime(ps, 4, endedBy);
            }
            if (ps.executeUpdate() == 0) {
                return false;
            }
        }
        receipts.end(conn, account, titleId, "revoked", endedBy == null ? Instant.now() : endedBy);
        return true;
    }

    private Optional<Membership> read(Connection conn, Account account, String titleId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT_ONE)) {
            bindKey(ps, account, titleId);
            return readAll(ps).stream().findFirst();
        }
    }

    private List<Membership> readAll(PreparedStatement ps) throws SQLException {
        List<Membership> memberships = new ArrayList<>();
        try (ResultSet row = ps.executeQuery()) {
            while (row.next()) {
                memberships.add(readMembership(row));
            }
        }
        return memberships;
    }

    /** The unique index refuses a taken name, and each driver says so in its own way. */
    private static boolean unlessNameTaken(Connection conn, Title title, Work<Boolean> write) throws SQLException {
        try {
            return write.run();
        } catch (SQLException e) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT 1 FROM membership_titles WHERE name = ? AND id <> ?")) {
                ps.setString(1, title.name());
                ps.setString(2, title.id());
                try (ResultSet row = ps.executeQuery()) {
                    if (row.next()) {
                        return false;
                    }
                }
            }
            throw e;
        }
    }

    /** Commits when the work answers true, and rolls back otherwise. */
    private static boolean inTransaction(Connection conn, Work<Boolean> work) throws SQLException {
        conn.setAutoCommit(false);
        try {
            boolean done = work.run();
            if (done) {
                conn.commit();
            } else {
                conn.rollback();
            }
            return done;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    private <T> CompletableFuture<T> supply(Query<T> query) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = dataSource.getConnection()) {
                return query.run(conn);
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }

    private interface Query<T> {
        T run(Connection conn) throws SQLException;
    }

    private interface Work<T> {
        T run() throws SQLException;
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
    private void bindKey(PreparedStatement statement, Account account, String titleId) throws SQLException {
        bindAccount(statement, account);
        statement.setString(3, titleId);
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
                row.getString("title_id"),
                row.getString("type"),
                readInstant(row, "ended_time"),
                updated != null ? updated : Instant.now());
    }
}
