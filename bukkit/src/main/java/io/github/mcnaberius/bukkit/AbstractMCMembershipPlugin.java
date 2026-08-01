package io.github.mcnaberius.bukkit;

import io.github.mcnaberius.api.database.IMembershipDatabase;
import io.github.mcnaberius.api.identity.IdentitySource;
import io.github.mcnaberius.bukkit.commands.MembershipCommand;
import io.github.mcnaberius.bukkit.config.MembershipTypeTextures;
import io.github.mcnaberius.bukkit.gui.MembershipGuiListener;
import io.github.mcnaberius.bukkit.identity.MCIdentityBridge;
import io.github.mcnaberius.bukkit.scheduler.PlatformScheduler;
import io.github.mcnaberius.bukkit.scheduler.PlatformTask;
import io.github.mcnaberius.bukkit.scheduler.Schedulers;
import io.github.mcnaberius.common.MCMembershipManager;
import io.github.mcnaberius.common.MCMembershipProvider;
import io.github.mcnaberius.common.database.mongodb.MCMembershipMongoDB;
import io.github.mcnaberius.common.database.mysql.MCMembershipMySQL;
import io.github.mcnaberius.common.database.postgresql.MCMembershipPostgreSQL;
import io.github.mcnaberius.common.database.sqlite.MCMembershipSQLite;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Shared bootstrap for every platform entry point.
 * <p>
 * The enable/disable lifecycle, config loading, database wiring, MCIdentity
 * integration, and cache maintenance are identical across SpigotMC, PaperMC, and
 * Folia. Each platform module supplies only its scheduler via
 * {@link #createScheduler()} and extends this class with a concrete entry point.
 * </p>
 */
public abstract class AbstractMCMembershipPlugin extends JavaPlugin {

    /**
     * Manager for handling core membership data, caching, and interactions.
     */
    private MCMembershipManager manager;

    /**
     * Provider serving as the primary API entry point for memberships.
     */
    private MCMembershipProvider provider;

    /**
     * Handle to the repeating cache-prune task, cancelled on disable.
     */
    private PlatformTask pruneTask;

    /**
     * Supplies the platform specific scheduler installed during {@link #onEnable()}.
     * @return the scheduler implementation for this platform.
     */
    protected abstract PlatformScheduler createScheduler();

    @Override
    public void onEnable() {
        Schedulers.set(createScheduler());

        Logger logger = getLogger();

        saveDefaultConfig();
        if (!getConfig().getBoolean("enable", false)) {
            logger.warning("Plugin is set to 'enable: false' in config.yml. Shutting down MCMembership...");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        logger.info("License: " + getConfig().getString("license", "free"));

        logger.info("Initializing Database...");
        IMembershipDatabase database;
        try {
            database = createDatabase();
        } catch (Exception e) {
            logger.severe("Failed to initialize database: " + e.getMessage());
            e.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        if (database == null) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        // Initialize Manager and Provider
        this.manager = new MCMembershipManager(database);
        this.provider = new MCMembershipProvider(this.manager, database);

        // Bind membership data to the active MCIdentity identity (account type
        // "identity"). MCIdentity is resolved reflectively through its own
        // classloader, so it is never on this plugin's compile classpath; when it
        // cannot be bound the plugin keeps running with identity lookups
        // unavailable rather than failing to enable.
        Optional<MCIdentityBridge> bridge = MCIdentityBridge.resolve(
                this, getServer().getPluginManager().getPlugin(MCIdentityBridge.CORE_PLUGIN_NAME));
        bridge.ifPresent(identities ->
                identities.subscribe(new MCMembershipIdentityListener(this.provider, this.manager)));
        IdentitySource identities = bridge.map(IdentitySource.class::cast)
                .orElseGet(IdentitySource::unavailable);

        // The /membership GUI, showing the active identity's memberships.
        getServer().getPluginManager().registerEvents(new MembershipGuiListener(), this);
        PluginCommand membership = getCommand("membership");
        if (membership != null) {
            membership.setExecutor(new MembershipCommand(
                    this.provider, identities, MembershipTypeTextures.parse(getConfig()), logger));
        }

        // Periodically evict expired memberships from the cache, using the
        // scheduler appropriate for the running platform.
        long pruneMinutes = Math.max(1L, getConfig().getLong("cache.prune_interval_minutes", 5L));
        long pruneMillis = pruneMinutes * 60_000L;
        this.pruneTask = Schedulers.runAsyncAtFixedRate(this.manager::pruneExpired, pruneMillis, pruneMillis);

        logger.info("MCMembership Plugin has been successfully enabled!");
    }

    /**
     * Builds the storage backend selected by {@code database.type} in config.yml
     * — SQLite (the default), MySQL, PostgreSQL, or MongoDB.
     *
     * @return the configured database, or {@code null} when the type is unsupported.
     */
    private IMembershipDatabase createDatabase() {
        String dbType = getConfig().getString("database.type", "sqlite");

        if ("sqlite".equalsIgnoreCase(dbType)) {
            File dbFile = new File(getDataFolder(), getConfig().getString("database.sqlite.file", "mcmembership.db"));
            return new MCMembershipSQLite(dbFile);
        } else if ("mysql".equalsIgnoreCase(dbType)) {
            ConfigurationSection mysql = getConfig().getConfigurationSection("database.mysql");
            return new MCMembershipMySQL(
                    mysql.getString("host"),
                    mysql.getInt("port"),
                    mysql.getString("database"),
                    mysql.getString("username"),
                    mysql.getString("password"),
                    mysql.getBoolean("ssl"));
        } else if ("postgresql".equalsIgnoreCase(dbType)) {
            ConfigurationSection pg = getConfig().getConfigurationSection("database.postgresql");
            return new MCMembershipPostgreSQL(
                    pg.getString("host"),
                    pg.getInt("port"),
                    pg.getString("database"),
                    pg.getString("username"),
                    pg.getString("password"),
                    pg.getBoolean("ssl"));
        } else if ("mongodb".equalsIgnoreCase(dbType)) {
            ConfigurationSection mongo = getConfig().getConfigurationSection("database.mongodb");
            return new MCMembershipMongoDB(
                    mongo.getString("connection_string"),
                    mongo.getString("database"));
        }

        getLogger().severe("Unsupported database type: " + dbType + ". Shutting down...");
        return null;
    }

    @Override
    public void onDisable() {
        if (this.pruneTask != null) {
            this.pruneTask.cancel();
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
