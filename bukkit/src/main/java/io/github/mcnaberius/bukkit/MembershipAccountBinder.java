package io.github.mcnaberius.bukkit;

import io.github.mcnaberius.api.account.MembershipAccountSource;
import io.github.mcnaberius.api.model.AccountTypes;
import io.github.mcnaberius.bukkit.identity.MCIdentityBridge;
import io.github.mcnaberius.common.MCMembershipManager;
import io.github.mcnaberius.common.MCMembershipProvider;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Optional;
import java.util.logging.Logger;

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
 */
final class MembershipAccountBinder {

    private MembershipAccountBinder() {
    }

    /**
     * Binds this server's memberships to identities or to players.
     *
     * @param plugin   this plugin, for its logger and listener registration
     * @param provider the membership provider the cache listener warms through
     * @param manager  the manager whose cache the listener evicts
     * @return the account source every membership lookup goes through
     */
    static MembershipAccountSource bind(JavaPlugin plugin, MCMembershipProvider provider, MCMembershipManager manager) {
        Logger logger = plugin.getLogger();
        Plugin corePlugin = plugin.getServer().getPluginManager().getPlugin(MCIdentityBridge.CORE_PLUGIN_NAME);

        Optional<MCIdentityBridge> bridge = MCIdentityBridge.resolve(plugin, corePlugin);
        if (bridge.isPresent()) {
            MCIdentityBridge identities = bridge.get();
            identities.subscribe(new MCMembershipIdentityListener(provider, manager));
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
        plugin.getServer().getPluginManager().registerEvents(
                new MCMembershipPlayerListener(provider, manager), plugin);
        return MembershipAccountSource.players();
    }
}
