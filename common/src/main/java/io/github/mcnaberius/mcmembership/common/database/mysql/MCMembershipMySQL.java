package io.github.mcnaberius.mcmembership.common.database.mysql;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.mcengine.mclibs.common.MCLibsProvider;
import io.github.mcengine.mclibs.common.sql.SharedAccounts;
import io.github.mcnaberius.mcmembership.common.database.jdbc.AbstractJdbcMembershipDatabase;

import java.sql.SQLException;
import java.sql.Statement;

/**
 * MySQL Database implementation for MCMembership.
 */
public class MCMembershipMySQL extends AbstractJdbcMembershipDatabase {

    /** MySQL's ER_DUP_KEYNAME: the index already exists. */
    private static final int DUPLICATE_KEY_NAME = 1061;

    public MCMembershipMySQL(String host, int port, String database, String username, String password, boolean verifyTls) {
        super(dataSource(host, port, database, username, password, verifyTls), SharedAccounts.MYSQL, "DATETIME", " ON UPDATE CURRENT_TIMESTAMP");
    }

    private static HikariDataSource dataSource(String host, int port, String database, String username,
                                               String password, boolean verifyTls) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(MCLibsProvider.mysqlUrl(host, port, database, verifyTls));
        config.setUsername(username);
        config.setPassword(password);
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        config.setMaximumPoolSize(10);
        // CURRENT_TIMESTAMP then writes UTC, as every time column is read.
        config.setConnectionInitSql("SET time_zone = '+00:00'");
        return new HikariDataSource(config);
    }

    @Override
    protected void createIndex(Statement statement, String name, String columns) throws SQLException {
        try {
            statement.execute("CREATE INDEX " + name + " ON " + columns);
        } catch (SQLException e) {
            // MySQL has no CREATE INDEX IF NOT EXISTS, so every start after the first ends up here.
            if (e.getErrorCode() != DUPLICATE_KEY_NAME) {
                throw e;
            }
        }
    }

    @Override
    protected String upsertSql() {
        return "INSERT INTO memberships (account_type, account_uuid, title_id, ended_time) " +
               "VALUES (?, ?, ?, ?) " +
               "ON DUPLICATE KEY UPDATE ended_time = VALUES(ended_time)";
    }
}
