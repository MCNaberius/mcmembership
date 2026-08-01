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
     * <p>
     * Each constant carries the marker classes that identify it. A flavour
     * matches when <em>any</em> of its markers resolves, which keeps detection
     * working across server versions that moved or removed a marker: Paper, for
     * instance, dropped {@code com.destroystokyo.paper.PaperConfig} in 1.19 in
     * favour of the {@code io.papermc.paper.configuration} package.
     * </p>
     */
    public enum ServerPlatform {

        /** Folia — a regionised fork of Paper; the regionised server is server-internal. */
        FOLIA("io.papermc.paper.threadedregions.RegionizedServer"),

        /**
         * Paper and its forks. {@code AsyncTabCompleteEvent} is the primary marker:
         * it is part of the Paper API, absent from the plain Spigot API, and has
         * been present for the whole span this plugin supports. The configuration
         * classes are secondary markers for the modern (1.19+) and legacy servers.
         */
        PAPER("com.destroystokyo.paper.event.server.AsyncTabCompleteEvent",
                "io.papermc.paper.configuration.GlobalConfiguration",
                "com.destroystokyo.paper.PaperConfig"),

        /** Plain SpigotMC — the fallback when no more specific marker resolves. */
        SPIGOT();

        /**
         * Fully qualified marker class names that identify this flavour.
         */
        private final String[] markers;

        ServerPlatform(String... markers) {
            this.markers = markers;
        }

        /**
         * @return {@code true} if any marker class of this flavour is on the
         *         runtime classpath
         */
        private boolean matches() {
            for (String marker : markers) {
                if (classExists(marker)) {
                    return true;
                }
            }
            return false;
        }

        /**
         * Detects the running server flavour from its marker classes. Folia is
         * checked before Paper, and Paper before Spigot, because each is a
         * superset of the next — a Folia server also answers to the Paper markers.
         *
         * @return the detected flavour, or {@link #SPIGOT} when nothing more
         *         specific matches
         */
        public static ServerPlatform detect() {
            for (ServerPlatform platform : values()) {
                if (platform.matches()) {
                    return platform;
                }
            }
            return SPIGOT;
        }

        /**
         * @param name the fully qualified class name to probe for
         * @return {@code true} if the class is present on the runtime classpath
         */
        private static boolean classExists(String name) {
            try {
                Class.forName(name);
                return true;
            } catch (ClassNotFoundException | LinkageError e) {
                return false;
            }
        }
    }

    @Override
    protected PlatformScheduler createScheduler() {
        ServerPlatform platform = ServerPlatform.detect();
        switch (platform) {
            case FOLIA:
                getLogger().info("Detected Folia server. Installing the region-aware Folia scheduler.");
                // Folia-only types are confined to this branch, so the class is
                // never loaded — and never fails to link — on Spigot or Paper.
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
