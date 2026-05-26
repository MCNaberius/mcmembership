package io.github.mcnaberius.papermc;

import io.github.mcengine.mcextension.common.MCExtensionManager;
import io.github.mcnaberius.api.database.IMembershipDatabase;
import io.github.mcnaberius.common.MCMembershipManager;
import io.github.mcnaberius.common.MCMembershipProvider;
import io.github.mcnaberius.common.database.sqlite.MCMembershipSQLite;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.concurrent.Executor;
import java.util.logging.Logger;

/**
 * Main plugin class for MCMembership on PaperMC.
 */
public class MCMembershipPlugin extends JavaPlugin {

    /**
     * Manager handling the dynamic loading and unloading of extensions.
     */
    private MCExtensionManager extensionManager;
    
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

        if ("sqlite".equalsIgnoreCase(dbType)) {
            File dbFile = new File(getDataFolder(), getConfig().getString("database.sqlite.file", "mcmembership.db"));
            database = new MCMembershipSQLite(dbFile);
        } else {
            logger.severe("Unsupported database type: " + dbType + ". Shutting down...");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        
        // Initialize Manager and Provider
        this.manager = new MCMembershipManager(database);
        this.provider = new MCMembershipProvider(this.manager, database);

        logger.info("Loading extensions...");
        this.extensionManager = new MCExtensionManager(-1);
        Executor mainThreadExecutor = command -> Bukkit.getScheduler().runTask(this, command);
        this.extensionManager.loadAllExtensions(this, mainThreadExecutor);

        logger.info("MCMembership Plugin has been successfully enabled!");
    }

    @Override
    public void onDisable() {
        if (this.extensionManager != null) {
            Executor disableExecutor = command -> {
                if (this.isEnabled()) Bukkit.getScheduler().runTask(this, command);
                else command.run(); 
            };
            this.extensionManager.disableAllExtensions(this, disableExecutor);
        }
        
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
