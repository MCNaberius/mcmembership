package io.github.mcnaberius.mcmembership.common.database.mysql;

import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MCMembershipMySQLTest {

    private final MCMembershipMySQL db = mock(MCMembershipMySQL.class, CALLS_REAL_METHODS);

    @Test
    void anIndexFromAnEarlierStartIsKept() throws SQLException {
        Statement statement = failingWith(
                new SQLException("Duplicate key name 'idx_memberships_account'", "42000", 1061));
        assertDoesNotThrow(() -> db.createIndex(statement, "idx", "memberships (account_uuid)"));
    }

    @Test
    void anyOtherFailureIsReported() throws SQLException {
        // The driver leaves the SQL state null on some connection failures.
        SQLException failure = new SQLException("Connection lost");
        Statement statement = failingWith(failure);
        assertSame(failure, assertThrows(SQLException.class, () -> db.createIndex(statement, "idx", "memberships (account_uuid)")));
    }

    private static Statement failingWith(SQLException failure) throws SQLException {
        Statement statement = mock(Statement.class);
        when(statement.execute(anyString())).thenThrow(failure);
        return statement;
    }
}
