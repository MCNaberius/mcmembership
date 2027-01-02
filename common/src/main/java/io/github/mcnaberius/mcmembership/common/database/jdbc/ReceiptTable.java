package io.github.mcnaberius.mcmembership.common.database.jdbc;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.common.sql.SharedAccounts;
import io.github.mcnaberius.mcmembership.api.model.MembershipReceipt;
import io.github.mcnaberius.mcmembership.api.model.ReceiptCount;
import io.github.mcnaberius.mcmembership.api.model.ReceiptFilter;
import io.github.mcnaberius.mcmembership.api.model.Title;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The {@code membership_history} table: one row for each time an account got a title. Nothing deletes a row. */
final class ReceiptTable {

    private static final String KEY = "account_type = ? AND account_uuid = ? AND title_id = ?";
    private static final String EXPIRE = "UPDATE membership_history SET ended_at = ends_at, end_reason = 'expired' "
            + "WHERE ended_at IS NULL AND ends_at <= ? AND ";
    private static final String END = "UPDATE membership_history SET ended_at = ?, end_reason = ? "
            + "WHERE ended_at IS NULL AND " + KEY;
    private static final String INSERT = "INSERT INTO membership_history (id, account_type, account_uuid, title_id, "
            + "title_name, received_at, ends_at, given_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String FROM =
            " FROM membership_history h LEFT JOIN membership_titles t ON t.id = h.title_id WHERE 1 = 1";

    /** Whose time columns this table has. */
    private final AbstractJdbcMembershipDatabase dialect;

    private final SharedAccounts accounts;

    ReceiptTable(AbstractJdbcMembershipDatabase dialect, SharedAccounts accounts) {
        this.dialect = dialect;
        this.accounts = accounts;
    }

    void create(Statement statement, String timeType) throws SQLException {
        statement.execute("CREATE TABLE IF NOT EXISTS membership_history ("
                + "id VARCHAR(36) NOT NULL PRIMARY KEY, "
                + "account_type " + accounts.typeColumn() + " NOT NULL DEFAULT 'player', "
                + "account_uuid " + accounts.uuidColumn() + " NOT NULL, "
                + "title_id VARCHAR(36) NOT NULL, "
                + "title_name VARCHAR(50) NOT NULL, "
                + "received_at " + timeType + " NOT NULL, "
                + "ends_at " + timeType + " DEFAULT NULL, "
                + "ended_at " + timeType + " DEFAULT NULL, "
                + "end_reason VARCHAR(16) DEFAULT NULL, "
                + "given_by VARCHAR(64) DEFAULT NULL, "
                + SharedAccounts.FOREIGN_KEY + ")");
    }

    /** Writes that the account got the title. What it held of it before ends here. */
    void add(Connection conn, Account account, Title title, Instant endsAt, String givenBy) throws SQLException {
        Instant now = Instant.now();
        end(conn, account, title.id(), "replaced", now);
        try (PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, UUID.randomUUID().toString());
            bindKey(ps, 2, account, title.id());
            ps.setString(5, title.name());
            dialect.writeTime(ps, 6, now);
            dialect.writeTime(ps, 7, endsAt);
            ps.setString(8, givenBy);
            ps.executeUpdate();
        }
    }

    /** Ends what the account holds of the title: {@code expired} at its own end when that has passed, else now. */
    void end(Connection conn, Account account, String titleId, String reason, Instant now) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(EXPIRE + KEY)) {
            dialect.writeTime(ps, 1, now);
            bindKey(ps, 2, account, titleId);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = conn.prepareStatement(END)) {
            dialect.writeTime(ps, 1, now);
            ps.setString(2, reason);
            bindKey(ps, 3, account, titleId);
            ps.executeUpdate();
        }
    }

    /** Ends every time of the title that is past its end. */
    void expire(Connection conn, String titleId, Instant now) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(EXPIRE + "title_id = ?")) {
            dialect.writeTime(ps, 1, now);
            ps.setString(2, titleId);
            ps.executeUpdate();
        }
    }

    List<MembershipReceipt> receipts(Connection conn, ReceiptFilter filter) throws SQLException {
        return read(conn, "SELECT h.*, COALESCE(t.name, h.title_name) AS title" + FROM,
                " ORDER BY h.received_at DESC, CASE WHEN h.ended_at IS NULL THEN 0 ELSE 1 END", filter,
                row -> new MembershipReceipt(row.getString("account_type"), row.getString("account_uuid"),
                        row.getString("title_id"), row.getString("title"), dialect.readInstant(row, "received_at"),
                        dialect.readInstant(row, "ends_at"), dialect.readInstant(row, "ended_at"),
                        row.getString("end_reason"), row.getString("given_by")));
    }

    List<ReceiptCount> counts(Connection conn, ReceiptFilter filter) throws SQLException {
        return read(conn, "SELECT h.account_type, h.account_uuid, h.title_id, "
                        + "COALESCE(t.name, MAX(h.title_name)) AS title, COUNT(*) AS times, "
                        + "MIN(h.received_at) AS first_at, MAX(h.received_at) AS last_at" + FROM,
                " GROUP BY h.account_type, h.account_uuid, h.title_id, t.name "
                        + "ORDER BY COUNT(*) DESC, MAX(h.received_at) DESC", filter,
                row -> new ReceiptCount(row.getString("account_type"), row.getString("account_uuid"),
                        row.getString("title_id"), row.getString("title"), row.getLong("times"),
                        dialect.readInstant(row, "first_at"), dialect.readInstant(row, "last_at")));
    }

    private <T> List<T> read(Connection conn, String select, String order, ReceiptFilter filter, Row<T> mapper)
            throws SQLException {
        boolean oneAccount = filter.accountUuid() != null;
        String sql = select + (oneAccount ? " AND h.account_type = ? AND h.account_uuid = ?" : "")
                + (filter.titleId() != null ? " AND h.title_id = ?" : "") + order;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (oneAccount) {
                Account account = new Account(filter.accountType(), UUID.fromString(filter.accountUuid()));
                ps.setString(1, account.type());
                accounts.bindUuid(ps, 2, account);
            }
            if (filter.titleId() != null) {
                ps.setString(oneAccount ? 3 : 1, filter.titleId());
            }
            ps.setMaxRows(filter.limit());
            List<T> rows = new ArrayList<>();
            try (ResultSet row = ps.executeQuery()) {
                while (row.next()) {
                    rows.add(mapper.read(row));
                }
            }
            return rows;
        }
    }

    private void bindKey(PreparedStatement ps, int first, Account account, String titleId) throws SQLException {
        ps.setString(first, account.type());
        accounts.bindUuid(ps, first + 1, account);
        ps.setString(first + 2, titleId);
    }

    private interface Row<T> {
        T read(ResultSet row) throws SQLException;
    }
}
