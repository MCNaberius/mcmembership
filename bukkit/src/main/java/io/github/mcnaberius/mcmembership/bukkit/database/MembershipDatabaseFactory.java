package io.github.mcnaberius.mcmembership.bukkit.database;

import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.common.database.mongodb.MCMembershipMongoDB;
import io.github.mcnaberius.mcmembership.common.database.mysql.MCMembershipMySQL;
import io.github.mcnaberius.mcmembership.common.database.postgresql.MCMembershipPostgreSQL;
import io.github.mcnaberius.mcmembership.common.database.sqlite.MCMembershipSQLite;
import io.github.mcnaberius.mcmembership.common.central.MCMembershipCentral;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.util.logging.Logger;

/**
 * Reads {@code database.type} and its values from the settings and constructs
 * the matching {@link IMembershipDatabase} — SQLite (the default), MySQL,
 * PostgreSQL, MongoDB, or the central server.
 */
public final class MembershipDatabaseFactory {

    private MembershipDatabaseFactory() {
    }

    /**
     * Builds the storage backend selected by {@code database.type}.
     *
     * @param config     the settings of the plugin
     * @param dataFolder the plugin's data folder, where the SQLite file lives
     * @param logger     the plugin logger
     * @return the configured database, or {@code null} when the type is unsupported.
     */
    public static IMembershipDatabase create(FileConfiguration config, File dataFolder, Logger logger) {
        String dbType = config.getString("database.type", "sqlite");

        if ("sqlite".equalsIgnoreCase(dbType)) {
            File dbFile = new File(dataFolder, config.getString("database.sqlite.file", "mcmembership.db"));
            return new MCMembershipSQLite(dbFile);
        } else if ("mysql".equalsIgnoreCase(dbType)) {
            ConfigurationSection mysql = config.getConfigurationSection("database.mysql");
            return new MCMembershipMySQL(
                    mysql.getString("host"),
                    mysql.getInt("port"),
                    mysql.getString("database"),
                    mysql.getString("username"),
                    mysql.getString("password"),
                    mysql.getBoolean("ssl"));
        } else if ("postgresql".equalsIgnoreCase(dbType)) {
            ConfigurationSection pg = config.getConfigurationSection("database.postgresql");
            return new MCMembershipPostgreSQL(
                    pg.getString("host"),
                    pg.getInt("port"),
                    pg.getString("database"),
                    pg.getString("username"),
                    pg.getString("password"),
                    pg.getBoolean("ssl"));
        } else if ("mongodb".equalsIgnoreCase(dbType)) {
            ConfigurationSection mongo = config.getConfigurationSection("database.mongodb");
            return new MCMembershipMongoDB(
                    mongo.getString("connection_string"),
                    mongo.getString("database"));
        } else if ("central".equalsIgnoreCase(dbType)) {
            // The central server's settings are the top-level block every
            // plugin on the network shares, not a database.* section.
            String url = config.getString("central_server.url", "");
            logger.info("Keeping memberships on the central server at " + url);
            return new MCMembershipCentral(
                    url,
                    config.getString("central_server.token", ""),
                    config.getInt("central_server.timeout_seconds", 120));
        }

        logger.severe("Unsupported database type: " + dbType + ". Shutting down...");
        return null;
    }
}
