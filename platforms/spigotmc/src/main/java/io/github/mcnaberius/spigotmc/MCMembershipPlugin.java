package io.github.mcnaberius.spigotmc;

import io.github.mcnaberius.bukkit.AbstractMCMembershipPlugin;
import io.github.mcnaberius.bukkit.scheduler.BukkitPlatformScheduler;
import io.github.mcnaberius.bukkit.scheduler.PlatformScheduler;

/**
 * SpigotMC entry point. Installs the classic Bukkit scheduler and inherits the
 * shared bootstrap from {@link AbstractMCMembershipPlugin}.
 */
public class MCMembershipPlugin extends AbstractMCMembershipPlugin {

    @Override
    protected PlatformScheduler createScheduler() {
        return new BukkitPlatformScheduler(this);
    }
}
