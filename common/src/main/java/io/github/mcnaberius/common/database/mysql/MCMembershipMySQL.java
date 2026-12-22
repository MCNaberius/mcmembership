package io.github.mcnaberius.common.database.mysql;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.mcengine.mclibs.common.sql.SharedAccounts;
import io.github.mcnaberius.common.database.jdbc.AbstractJdbcMembershipDatabase;

import java.sql.SQLException;
import java.sql.Statement;

/**
 * MySQL Database implementation for MCMembership.
 */
public class MCMembershipMySQL extends AbstractJdbcMembershipDatabase {

    public MCMembershipMySQL(String host, int port, String database, String username, String password, boolean useSsl) {
        super(dataSource(host, port, database, username, password, useSsl), SharedAccounts.MYSQL, "DATETIME", " ON UPDATE CURRENT_TIMESTAMP");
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
    protected void createIndex(Statement statement) throws SQLException {
        try {
            statement.execute("CREATE INDEX idx_memberships_account ON memberships (account_uuid)");
        } catch (SQLException e) {
            if (!e.getSQLState().equals("42S11")) { // Ignore index already exists
                throw e;
            }
        }
    }

    @Override
    protected String upsertSql() {
        return "INSERT INTO memberships (account_type, account_uuid, type, ended_time) " +
               "VALUES (?, ?, ?, ?) " +
               "ON DUPLICATE KEY UPDATE ended_time = VALUES(ended_time)";
    }
}
