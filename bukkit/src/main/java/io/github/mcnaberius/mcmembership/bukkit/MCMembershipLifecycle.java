package io.github.mcnaberius.mcmembership.bukkit;

import io.github.mcengine.mclibs.api.agent.AgentAccess;
import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcengine.mclibs.bukkit.agent.AgentCommands;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.agent.AgentsConfig;
import io.github.mcengine.mclibs.bukkit.log.PluginLogs;
import io.github.mcengine.mclibs.bukkit.message.Messages;
import io.github.mcengine.mclibs.bukkit.message.PlayerAlerts;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformTask;
import io.github.mcengine.mclibs.bukkit.settings.PluginSettings;
import io.github.mcengine.mclibs.bukkit.version.PluginVersions;
import io.github.mcnaberius.mcmembership.api.account.MembershipAccountSource;
import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.bukkit.agents.BukkitMembershipToolPort;
import io.github.mcnaberius.mcmembership.bukkit.commands.MembershipCommand;
import io.github.mcnaberius.mcmembership.bukkit.commands.MembershipPermissions;
import io.github.mcnaberius.mcmembership.common.Titles;
import io.github.mcnaberius.mcmembership.bukkit.commands.TitleCommands;
import io.github.mcnaberius.mcmembership.bukkit.database.MembershipDatabaseFactory;
import io.github.mcnaberius.mcmembership.bukkit.gui.MembershipGui;
import io.github.mcnaberius.mcmembership.bukkit.gui.MembershipGuiListener;
import io.github.mcnaberius.mcmembership.common.MCMembershipProvider;
import io.github.mcnaberius.mcmembership.common.MembershipCache;
import io.github.mcnaberius.mcmembership.common.MembershipChanges;
import io.github.mcnaberius.mcmembership.common.MembershipHistory;
import io.github.mcnaberius.mcmembership.common.MembershipLogEntries;
import io.github.mcnaberius.mcmembership.tools.MembershipTools;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.ChatColor;

/**
 * MCMembership's start and stop on SpigotMC, PaperMC and Folia.
 */
final class MCMembershipLifecycle {

    private final JavaPlugin plugin;

    /**
     * The database, closed on disable.
     */
    private IMembershipDatabase database;

    /**
     * The writes, waited for on disable.
     */
    private MembershipChanges changes;

    /**
     * Handle to the repeating cache-prune task, cancelled on disable.
     */
    private PlatformTask pruneTask;

    /**
     * @param plugin The plugin this starts and stops.
     */
    MCMembershipLifecycle(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /** Starts the plugin. */
    void start() {
        Logger logger = plugin.getLogger();

        PluginSettings.load(plugin, DefaultSettings.YAML);

        AgentAccess agents = AgentsConfig.access(plugin);
        logger.info("AI agent model: " + (agents.settings().globalModel(Modality.TEXT)
                ? "global (MCAgents)" : agents.settings().model(Modality.TEXT)));

        logger.info("Initializing Database...");
        IMembershipDatabase created = null;
        try {
            created = MembershipDatabaseFactory.create(plugin.getConfig(), plugin.getDataFolder(), logger);
            if (created != null) {
                created.initialize().join();
            }
        } catch (Exception e) {
            logger.severe("Failed to initialize database: " + e.getMessage());
            e.printStackTrace();
            if (created != null) {
                created.close().join();
            }
            plugin.getServer().getPluginManager().disablePlugin(plugin);
            return;
        }
        if (created == null) {
            plugin.getServer().getPluginManager().disablePlugin(plugin);
            return;
        }

        this.database = PluginLogs.of(plugin)
                .observe(IMembershipDatabase.class, created, MembershipLogEntries::describe);
        MembershipCache cache = new MembershipCache(this.database);

        Titles titles = new Titles(this.database, cache);
        MembershipAccountSource accounts = MembershipAccountSource.players();
        this.changes = new MembershipChanges(this.database, cache, titles,
                new MembershipAlerts(accounts.accountType(),
                        new PlayerAlerts(plugin, Messages.of(ChatColor.GOLD, "MCMembership"))));

        // Every membership belongs to the player: a profession change never moves
        // memberships, so join and quit are all the cache has to follow.
        MCMembershipProvider provider = new MCMembershipProvider(
                cache, this.changes, accounts, agents, titles,
                new MembershipHistory(this.database, titles));
        plugin.getServer().getPluginManager().registerEvents(new MCMembershipPlayerListener(provider), plugin);
        logger.info("Memberships are bound to the player account (account type \"" + provider.accountType() + "\").");

        PlatformScheduler scheduler = PlatformSchedulers.create(plugin);
        BukkitMembershipActions actions = new BukkitMembershipActions(plugin.getServer(), provider);
        registerCommand(provider, actions, new MembershipGui(scheduler));
        registerAgentTools(provider, actions);
        // Tab completion offers the titles of the last read.
        provider.listTitles().exceptionally(failure -> {
            logger.log(Level.WARNING, "Could not read the titles", failure);
            return List.of();
        });

        // Periodically evict old answers from the cache and take away what has ended.
        long pruneMillis = Math.max(1L, plugin.getConfig().getLong("cache.prune_interval_minutes", 5L)) * 60_000L;
        this.pruneTask = scheduler.runAsyncTimer(() -> {
            cache.prune();
            provider.expireMemberships().exceptionally(failure -> {
                logger.log(Level.WARNING, "Could not take away the ended memberships", failure);
                return List.of();
            });
        }, pruneMillis, pruneMillis);

        plugin.getServer().getServicesManager()
                .register(MCMembershipProvider.class, provider, plugin, ServicePriority.Normal);
        logger.info("MCMembership Plugin has been successfully enabled!");
    }

    /**
     * Wires {@code /membership} and the clicks inside its GUI.
     */
    private void registerCommand(MCMembershipProvider provider, BukkitMembershipActions actions, MembershipGui gui) {
        plugin.getServer().getPluginManager().registerEvents(new MembershipGuiListener(gui), plugin);
        PluginCommand membership = plugin.getCommand("membership");
        if (membership != null) {
            MembershipCommand command = new MembershipCommand(
                    provider, plugin.getConfig().getString("default_texture"),
                    new TitleCommands(actions, provider::knownTitleNames, plugin.getLogger()), gui, plugin.getLogger());
            membership.setExecutor(command);
            membership.setTabCompleter(command);
            PluginVersions.enable(plugin, "membership", MembershipPermissions.VERSION);
            AgentCommands.enable(plugin, "membership", "mcnaberius.mcmembership.command");
            PluginLogs.enable(plugin, "membership", "mcnaberius.mcmembership.command");
        }
    }

    /**
     * Hands the membership tools to MCAgents, when it is running.
     */
    private void registerAgentTools(MCMembershipProvider provider, BukkitMembershipActions actions) {
        AgentServices.find(plugin).ifPresent(service ->
                service.registerCategory(MembershipTools.CATEGORY_ID, MembershipTools.CATEGORY_DESCRIPTION));
        AgentServices.register(plugin,
                MembershipTools.all(new BukkitMembershipToolPort(plugin, provider), actions));
    }

    /** Stops the plugin, also after a refused or failed start. */
    void stop() {
        if (this.pruneTask != null) {
            this.pruneTask.cancel();
        }

        plugin.getServer().getServicesManager().unregisterAll(plugin);
        if (this.database != null) {
            if (this.changes != null) {
                finishChanges();
            }
            this.database.close().join();
        }

        plugin.getLogger().info("MCMembership Plugin has been disabled!");
    }

    private void finishChanges() {
        try {
            this.changes.finish().orTimeout(10, TimeUnit.SECONDS).join();
        } catch (CompletionException e) {
            plugin.getLogger().log(Level.WARNING, "A membership change was not saved before the stop", e.getCause());
        }
    }
}
