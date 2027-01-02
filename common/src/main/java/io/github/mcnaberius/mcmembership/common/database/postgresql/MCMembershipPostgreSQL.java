package io.github.mcnaberius.mcmembership.common.database.postgresql;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.mcengine.mclibs.common.MCLibsProvider;
import io.github.mcengine.mclibs.common.sql.SharedAccounts;
import io.github.mcnaberius.mcmembership.common.database.jdbc.AbstractJdbcMembershipDatabase;

/**
 * PostgreSQL Database implementation for MCMembership.
 */
public class MCMembershipPostgreSQL extends AbstractJdbcMembershipDatabase {

    public MCMembershipPostgreSQL(String host, int port, String database, String username, String password, boolean verifyTls) {
        super(dataSource(host, port, database, username, password, verifyTls), SharedAccounts.POSTGRESQL, "TIMESTAMPTZ", "");
    }

    private static HikariDataSource dataSource(String host, int port, String database, String username,
                                               String password, boolean verifyTls) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(MCLibsProvider.postgresqlUrl(host, port, database, verifyTls));
        config.setUsername(username);
        config.setPassword(password);
        config.setDriverClassName("org.postgresql.Driver");
        config.setMaximumPoolSize(10);
        return new HikariDataSource(config);
    }

    @Override
    protected String upsertSql() {
        return "INSERT INTO memberships (account_type, account_uuid, title_id, ended_time, updated_at) " +
               "VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP) " +
               "ON CONFLICT (account_type, account_uuid, title_id) " +
               "DO UPDATE SET ended_time = EXCLUDED.ended_time, updated_at = CURRENT_TIMESTAMP";
    }
}
