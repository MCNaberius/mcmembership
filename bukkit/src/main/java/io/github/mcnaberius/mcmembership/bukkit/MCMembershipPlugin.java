package io.github.mcnaberius.mcmembership.bukkit;

import org.bukkit.plugin.java.JavaPlugin;

/**
 * The class the server loads. It only hands the server's calls to {@link MCMembershipLifecycle};
 * the API of the plugin is {@code MCMembershipProvider}.
 */
public final class MCMembershipPlugin extends JavaPlugin {

    private MCMembershipLifecycle lifecycle;

    @Override
    public void onEnable() {
        lifecycle = new MCMembershipLifecycle(this);
        lifecycle.start();
    }

    @Override
    public void onDisable() {
        lifecycle.stop();
    }
}
