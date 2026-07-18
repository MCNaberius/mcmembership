package io.github.mcnaberius.engine;

import io.github.mcnaberius.bukkit.AbstractMCMembershipPlugin;
import io.github.mcnaberius.bukkit.scheduler.BukkitPlatformScheduler;
import io.github.mcnaberius.bukkit.scheduler.PlatformScheduler;
import io.github.mcnaberius.foliamc.scheduler.FoliaPlatformScheduler;

/**
 * Universal ("central loader") entry point. A single jar runs on SpigotMC,
 * PaperMC, and Folia: the server flavour is detected at enable time and the
 * matching {@link PlatformScheduler} is installed, so runtime behaviour is
 * identical to the dedicated per-platform jars.
 */
public class MCMembershipEnginePlugin extends AbstractMCMembershipPlugin {

    /**
     * The Bukkit server flavours this universal jar can run on, ordered from the
     * most specific (Folia) to the least (Spigot).
     */
    public enum ServerPlatform { FOLIA, PAPER, SPIGOT }

    /**
     * Detects the running server flavour with marker classes. Folia (a regionised
     * fork of Paper) is checked before Paper, and Paper before Spigot, because
     * each is a superset of the next.
     *
     * @return the detected {@link ServerPlatform}.
     */
    private ServerPlatform detectPlatform() {
        if (classExists("io.papermc.paper.threadedregions.RegionizedServer")) {
            return ServerPlatform.FOLIA;
        }
        if (classExists("com.destroystokyo.paper.PaperConfig")) {
            return ServerPlatform.PAPER;
        }
        return ServerPlatform.SPIGOT;
    }

    /**
     * @param name the fully qualified class name to probe for
     * @return {@code true} if the class is present on the runtime classpath
     */
    private boolean classExists(String name) {
        try {
            Class.forName(name);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    @Override
    protected PlatformScheduler createScheduler() {
        switch (detectPlatform()) {
            case FOLIA:
                getLogger().info("Detected Folia server. Installing the region-aware Folia scheduler.");
                return new FoliaPlatformScheduler(this);
            case PAPER:
                getLogger().info("Detected Paper server. Installing the Bukkit scheduler.");
                return new BukkitPlatformScheduler(this);
            case SPIGOT:
            default:
                getLogger().info("Detected Spigot server. Installing the Bukkit scheduler.");
                return new BukkitPlatformScheduler(this);
        }
    }
}
