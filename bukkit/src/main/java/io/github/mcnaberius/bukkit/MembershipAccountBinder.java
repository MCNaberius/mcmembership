package io.github.mcnaberius.bukkit;

import io.github.mcnaberius.api.account.MembershipAccountSource;
import io.github.mcnaberius.api.model.AccountTypes;
import io.github.mcnaberius.common.MCMembershipManager;
import io.github.mcnaberius.common.MCMembershipProvider;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Binds this server's memberships to the player account, and registers the
 * cache lifecycle that binding needs.
 * <p>
 * Every membership belongs to the player: account type {@code "player"}, keyed
 * by the player UUID. MCIdentity keeps one character per player, wearing one
 * profession at a time, so a profession change never moves memberships and
 * leaves nothing in the cache to clear. The cache is warmed on join and evicted
 * on quit by {@link MCMembershipPlayerListener}.
 * </p>
 */
final class MembershipAccountBinder {

    private MembershipAccountBinder() {
    }

    /**
     * Binds this server's memberships to player accounts.
     *
     * @param plugin   this plugin, for its logger and listener registration
     * @param provider the membership provider the cache listener warms through
     * @param manager  the manager whose cache the listener evicts
     * @return the account source every membership lookup goes through
     */
    static MembershipAccountSource bind(JavaPlugin plugin, MCMembershipProvider provider, MCMembershipManager manager) {
        plugin.getServer().getPluginManager().registerEvents(
                new MCMembershipPlayerListener(provider, manager), plugin);
        plugin.getLogger().info("Memberships are bound to the player account (account type \""
                + AccountTypes.PLAYER + "\").");
        return MembershipAccountSource.players();
    }
}
