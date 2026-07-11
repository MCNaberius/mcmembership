package io.github.mcnaberius.papermc;

import io.github.mcnaberius.api.database.IMembershipDatabase;
import io.github.mcnaberius.common.MCMembershipManager;
import io.github.mcnaberius.common.MCMembershipProvider;
import io.github.mcnaberius.common.database.mongodb.MCMembershipMongoDB;
import io.github.mcnaberius.common.database.mysql.MCMembershipMySQL;
import io.github.mcnaberius.common.database.postgresql.MCMembershipPostgreSQL;
import io.github.mcnaberius.common.database.sqlite.MCMembershipSQLite;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.logging.Logger;

/**
 * Main plugin class for MCMembership on PaperMC.
 */
public class MCMembershipPlugin extends JavaPlugin {

    /**
     * Manager for handling core membership data, caching, and interactions.
     */
    private MCMembershipManager manager;

    /**
     * Provider serving as the primary API entry point for memberships.
     */
    private MCMembershipProvider provider;

    @Override
    public void onEnable() {
        Logger logger = getLogger();
        
        saveDefaultConfig();
        if (!getConfig().getBoolean("enable", false)) {
            logger.warning("Plugin is set to 'enable: false' in config.yml. Shutting down MCMembership...");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        logger.info("License: " + getConfig().getString("license", "free"));

        logger.info("Initializing Database...");
        String dbType = getConfig().getString("database.type", "sqlite");
        IMembershipDatabase database;

        try {
            if ("sqlite".equalsIgnoreCase(dbType)) {
                File dbFile = new File(getDataFolder(), getConfig().getString("database.sqlite.file", "mcmembership.db"));
                database = new MCMembershipSQLite(dbFile);
            } else if ("mysql".equalsIgnoreCase(dbType)) {
                ConfigurationSection mysql = getConfig().getConfigurationSection("database.mysql");
                database = new MCMembershipMySQL(
                        mysql.getString("host"),
                        mysql.getInt("port"),
                        mysql.getString("database"),
                        mysql.getString("username"),
                        mysql.getString("password"),
                        mysql.getBoolean("ssl")
                );
            } else if ("postgresql".equalsIgnoreCase(dbType)) {
                ConfigurationSection pg = getConfig().getConfigurationSection("database.postgresql");
                database = new MCMembershipPostgreSQL(
                        pg.getString("host"),
                        pg.getInt("port"),
                        pg.getString("database"),
                        pg.getString("username"),
                        pg.getString("password"),
                        pg.getBoolean("ssl")
                );
            } else if ("mongodb".equalsIgnoreCase(dbType)) {
                ConfigurationSection mongo = getConfig().getConfigurationSection("database.mongodb");
                database = new MCMembershipMongoDB(
                        mongo.getString("connection_string"),
                        mongo.getString("database")
                );
            } else {
                logger.severe("Unsupported database type: " + dbType + ". Shutting down...");
                getServer().getPluginManager().disablePlugin(this);
                return;
            }
        } catch (Exception e) {
            logger.severe("Failed to initialize database: " + e.getMessage());
            e.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        
        // Initialize Manager and Provider
        this.manager = new MCMembershipManager(database);
        this.provider = new MCMembershipProvider(this.manager, database);

        logger.info("MCMembership Plugin has been successfully enabled!");
    }

    @Override
    public void onDisable() {
        if (this.provider != null) {
            this.provider.shutdown().join();
        }

        getLogger().info("MCMembership Plugin has been disabled!");
    }

    /**
     * Gets the MCMembershipManager instance.
     * @return The active MCMembershipManager.
     */
    public MCMembershipManager getManager() {
        return this.manager;
    }

    /**
     * Gets the main membership provider instance.
     * @return The active MCMembershipProvider.
     */
    public MCMembershipProvider getProvider() {
        return this.provider;
    }
}
