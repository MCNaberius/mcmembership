package io.github.mcnaberius.foliamc;

import io.github.mcnaberius.bukkit.AbstractMCMembershipPlugin;
import io.github.mcnaberius.bukkit.scheduler.PlatformScheduler;
import io.github.mcnaberius.foliamc.scheduler.FoliaPlatformScheduler;

/**
 * Folia entry point. Installs the region-aware scheduler and inherits the shared
 * bootstrap from {@link AbstractMCMembershipPlugin}.
 */
public class MCMembershipPlugin extends AbstractMCMembershipPlugin {

    @Override
    protected PlatformScheduler createScheduler() {
        return new FoliaPlatformScheduler(this);
    }
}
