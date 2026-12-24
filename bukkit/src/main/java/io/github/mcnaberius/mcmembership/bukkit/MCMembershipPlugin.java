package io.github.mcnaberius.mcmembership.bukkit;

import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.agent.AgentsConfig;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformTask;
import io.github.mcnaberius.mcmembership.api.account.MembershipAccountSource;
import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.bukkit.agents.BukkitMembershipToolPort;
import io.github.mcnaberius.mcmembership.bukkit.commands.MembershipCommand;
import io.github.mcnaberius.mcmembership.bukkit.config.MembershipTypeTextures;
import io.github.mcnaberius.mcmembership.bukkit.database.MembershipDatabaseFactory;
import io.github.mcnaberius.mcmembership.bukkit.gui.MembershipGui;
import io.github.mcnaberius.mcmembership.bukkit.gui.MembershipGuiListener;
import io.github.mcnaberius.mcmembership.common.MCMembershipProvider;
import io.github.mcnaberius.mcmembership.common.MembershipCache;
import io.github.mcnaberius.mcmembership.common.MembershipChanges;
import io.github.mcnaberius.mcmembership.tools.MembershipTools;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Logger;

/**
 * MCMembership's entry point on SpigotMC, PaperMC and Folia.
 */
public final class MCMembershipPlugin extends JavaPlugin {

    /**
     * The database, closed on disable.
     */
    private IMembershipDatabase database;

    /**
     * Handle to the repeating cache-prune task, cancelled on disable.
     */
    private PlatformTask pruneTask;

    /**
     * The {@code agents} block of config.yml, all {@code global} until enabled.
     */
    private AgentsSettings agentsSettings = new AgentsSettings(null, null);

    @Override
    public void onEnable() {
        Logger logger = getLogger();

        saveDefaultConfig();
        if (!getConfig().getBoolean("enable", false)) {
            logger.warning("Plugin is set to 'enable: false' in config.yml. Shutting down MCMembership...");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.agentsSettings = AgentsConfig.read(getConfig());
        logger.info("AI agent model: " + (this.agentsSettings.globalModel(Modality.TEXT)
                ? "global (MCAgents)" : this.agentsSettings.model(Modality.TEXT)));

        logger.info("Initializing Database...");
        IMembershipDatabase created = null;
        try {
            created = MembershipDatabaseFactory.create(getConfig(), getDataFolder(), logger);
            if (created != null) {
                created.initialize().join();
            }
        } catch (Exception e) {
            logger.severe("Failed to initialize database: " + e.getMessage());
            e.printStackTrace();
            if (created != null) {
                created.close().join();
            }
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        if (created == null) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.database = created;
        MembershipCache cache = new MembershipCache(created);

        // Every membership belongs to the player: a profession change never moves
        // memberships, so join and quit are all the cache has to follow.
        MCMembershipProvider provider = new MCMembershipProvider(
                cache, new MembershipChanges(created, cache), MembershipAccountSource.players());
        getServer().getPluginManager().registerEvents(new MCMembershipPlayerListener(provider), this);
        logger.info("Memberships are bound to the player account (account type \"" + provider.accountType() + "\").");

        PlatformScheduler scheduler = PlatformSchedulers.create(this);
        registerCommand(provider, new MembershipGui(scheduler));
        registerAgentTools(provider);

        // Periodically evict expired memberships from the cache.
        long pruneMillis = Math.max(1L, getConfig().getLong("cache.prune_interval_minutes", 5L)) * 60_000L;
        this.pruneTask = scheduler.runAsyncTimer(cache::pruneExpired, pruneMillis, pruneMillis);

        getServer().getServicesManager()
                .register(MCMembershipProvider.class, provider, this, ServicePriority.Normal);
        logger.info("MCMembership Plugin has been successfully enabled!");
    }

    /**
     * Wires {@code /membership} and the clicks inside its GUI.
     */
    private void registerCommand(MCMembershipProvider provider, MembershipGui gui) {
        getServer().getPluginManager().registerEvents(new MembershipGuiListener(gui), this);
        PluginCommand membership = getCommand("membership");
        if (membership != null) {
            MembershipCommand command = new MembershipCommand(
                    provider, MembershipTypeTextures.parse(getConfig()), gui, getLogger());
            membership.setExecutor(command);
            membership.setTabCompleter(command);
        }
    }

    /**
     * Hands the read-only membership tools to MCAgents, when it is running.
     */
    private void registerAgentTools(MCMembershipProvider provider) {
        AgentServices.find(this).ifPresent(service ->
                service.registerCategory(MembershipTools.CATEGORY_ID, MembershipTools.CATEGORY_DESCRIPTION));
        AgentServices.register(this,
                MembershipTools.all(new BukkitMembershipToolPort(this, provider)));
    }

    @Override
    public void onDisable() {
        if (this.pruneTask != null) {
            this.pruneTask.cancel();
        }

        getServer().getServicesManager().unregisterAll(this);
        if (this.database != null) {
            this.database.close().join();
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
        return this.agentsSettings.resolveModel(Modality.TEXT, AgentServices.find(this));
    }

    /**
     * Gets the OpenRouter API key this plugin's agent work spends:
     * {@code agents.token}, or MCAgents' own {@code agents.token} when it is
     * {@code global}.
     * @return the key, blank when it is global and MCAgents has none.
     */
    public String getAgentsToken() {
        return this.agentsSettings.resolveToken(AgentServices.find(this));
    }
}
