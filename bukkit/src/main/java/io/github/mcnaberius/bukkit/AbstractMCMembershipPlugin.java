package io.github.mcnaberius.bukkit;

import io.github.mcnaberius.api.account.MembershipAccountSource;
import io.github.mcnaberius.api.database.IMembershipDatabase;
import io.github.mcnaberius.api.model.AccountTypes;
import io.github.mcnaberius.bukkit.agents.BukkitMembershipToolPort;
import io.github.mcnaberius.bukkit.agents.MCAgentsGlobal;
import io.github.mcnaberius.bukkit.agents.MCAgentsToolRegistrar;
import io.github.mcnaberius.bukkit.commands.MembershipCommand;
import io.github.mcnaberius.bukkit.config.AgentsSettings;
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
import io.github.mcnaberius.mcmembership.common.central.MCMembershipCentral;
import io.github.mcnaberius.tools.CheckMyMembershipTool;
import io.github.mcnaberius.tools.GetMyMembershipsTool;
import io.github.mcnaberius.tools.MembershipToolPort;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.List;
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
 * <p>
 * MCIdentity is optional. {@link #bindAccountSource()} decides once, at enable
 * time, whether memberships are keyed to identities or to player accounts, and
 * everything downstream reads that decision off the resulting
 * {@link MembershipAccountSource} rather than testing for the plugin again.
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
     * The account memberships are keyed to on this server, chosen at enable time.
     */
    private MembershipAccountSource accounts;

    /**
     * Handle to the repeating cache-prune task, cancelled on disable.
     */
    private PlatformTask pruneTask;

    /**
     * The {@code agents} block of config.yml — the model and OpenRouter key this
     * plugin's agent work runs on. Both are {@code global} until
     * {@link #onEnable()} has read the file.
     */
    private AgentsSettings agentsSettings = new AgentsSettings(AgentsSettings.GLOBAL, null);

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

        // The model and key agent work runs on; 'global' defers to MCAgents.
        // The key itself is never logged.
        this.agentsSettings = AgentsSettings.read(getConfig());
        logger.info("AI agent model: " + (this.agentsSettings.globalModel(AgentsSettings.Modality.TEXT) ? "global (MCAgents)" : this.agentsSettings.model(AgentsSettings.Modality.TEXT)));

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

        // Decide what a membership belongs to on this server, and register the
        // cache lifecycle for that binding. Both paths keep MCIdentity off the
        // compile classpath; only the reflective bridge ever names it.
        this.accounts = bindAccountSource();

        // The /membership GUI, showing the viewer's own account's memberships.
        getServer().getPluginManager().registerEvents(new MembershipGuiListener(), this);
        PluginCommand membership = getCommand("membership");
        if (membership != null) {
            MembershipCommand command = new MembershipCommand(
                    this.provider, this.accounts, MembershipTypeTextures.parse(getConfig()), logger);
            membership.setExecutor(command);
            membership.setTabCompleter(command);
        }

        // Read-only AI tools for MCAgents, when it is installed. MCAgents is a
        // softdepend reached by reflection, so its absence costs one info line.
        registerAgentTools();

        // Periodically evict expired memberships from the cache, using the
        // scheduler appropriate for the running platform.
        long pruneMinutes = Math.max(1L, getConfig().getLong("cache.prune_interval_minutes", 5L));
        long pruneMillis = pruneMinutes * 60_000L;
        this.pruneTask = Schedulers.runAsyncAtFixedRate(this.manager::pruneExpired, pruneMillis, pruneMillis);

        logger.info("MCMembership Plugin has been successfully enabled!");
    }

    /**
     * Chooses the account memberships are keyed to on this server, and registers
     * the cache lifecycle that binding needs.
     * <p>
     * MCIdentity is a {@code softdepend}, so it may simply not be installed.
     * When it is, memberships belong to the player's active identity (account
     * type {@code "identity"}) and are warmed on equip and evicted on unequip.
     * When it is not — or when it is installed but exposes a surface this
     * release cannot bind to — memberships belong to the player account itself
     * (account type {@code "player"}), warmed on join and evicted on quit.
     * </p>
     * <p>
     * The choice is made once and never revisited, which is what keeps the two
     * bindings from mixing: a server does not hold some memberships under one
     * account type and some under the other.
     * </p>
     *
     * @return the account source every membership lookup goes through
     */
    private MembershipAccountSource bindAccountSource() {
        Logger logger = getLogger();
        Plugin corePlugin = getServer().getPluginManager().getPlugin(MCIdentityBridge.CORE_PLUGIN_NAME);

        Optional<MCIdentityBridge> bridge = MCIdentityBridge.resolve(this, corePlugin);
        if (bridge.isPresent()) {
            MCIdentityBridge identities = bridge.get();
            identities.subscribe(new MCMembershipIdentityListener(this.provider, this.manager));
            logger.info("Found " + MCIdentityBridge.CORE_PLUGIN_NAME
                    + ". Memberships are bound to the active identity (account type \""
                    + AccountTypes.IDENTITY + "\").");
            return MembershipAccountSource.identities(identities);
        }

        // Either MCIdentity is absent, or it is present but could not be bound —
        // resolve() has already logged the second case. Both leave this server
        // with no identities to key to, so memberships belong to the player.
        if (corePlugin == null) {
            logger.info(MCIdentityBridge.CORE_PLUGIN_NAME
                    + " is not installed. Memberships are bound to the player account (account type \""
                    + AccountTypes.PLAYER + "\").");
        }
        getServer().getPluginManager().registerEvents(
                new MCMembershipPlayerListener(this.provider, this.manager), this);
        return MembershipAccountSource.players();
    }

    /**
     * Hands the membership AI tools to MCAgents, if it is installed and enabled.
     * Every failure degrades to a single log line inside the registrar; this
     * never stops the plugin enabling.
     */
    private void registerAgentTools() {
        MembershipToolPort port = new BukkitMembershipToolPort(this, this.provider, this.accounts);
        MCAgentsToolRegistrar.register(
                getServer().getPluginManager().getPlugin(MCAgentsToolRegistrar.PLUGIN_NAME),
                List.of(new GetMyMembershipsTool(port), new CheckMyMembershipTool(port)),
                getLogger());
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
        } else if ("central".equalsIgnoreCase(dbType)) {
            // The central server's settings are the top-level block every
            // plugin on the network shares, not a database.* section.
            String url = getConfig().getString("central_server.url", "");
            getLogger().info("Keeping memberships on the central server at " + url);
            return new MCMembershipCentral(
                    url,
                    getConfig().getString("central_server.token", ""),
                    getConfig().getInt("central_server.timeout_seconds", 120));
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
     * Gets the {@code agents} block as written in config.yml.
     * @return the settings; {@code global} values are not resolved here.
     */
    public AgentsSettings getAgentsSettings() {
        return this.agentsSettings;
    }

    /**
     * Gets the model this plugin's agent work runs on: {@code agents.text}, or
     * MCAgents' own {@code agents.text} when it is {@code global}.
     * @return the model, blank when it is global and MCAgents has none.
     */
    public String getAgentsModel() {
        return this.agentsSettings.resolveModel(AgentsSettings.Modality.TEXT, new MCAgentsGlobal());
    }

    /**
     * Gets the OpenRouter API key this plugin's agent work spends:
     * {@code agents.token}, or MCAgents' own {@code agents.token} when it is
     * {@code global}.
     * @return the key, blank when it is global and MCAgents has none.
     */
    public String getAgentsToken() {
        return this.agentsSettings.resolveToken(new MCAgentsGlobal());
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

    /**
     * Gets the account binding chosen for this server.
     * <p>
     * A third-party plugin storing its own memberships should key them the way
     * this server does — {@code identity} where MCIdentity is installed,
     * {@code player} where it is not — rather than hard-coding either. Reading
     * the type off this source is how a consumer gets that right on both.
     * </p>
     *
     * @return the active account source, or {@code null} before the plugin has
     *         enabled or after a failed enable.
     */
    public MembershipAccountSource getAccountSource() {
        return this.accounts;
    }
}
