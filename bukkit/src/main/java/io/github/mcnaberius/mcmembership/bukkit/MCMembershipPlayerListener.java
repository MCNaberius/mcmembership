package io.github.mcnaberius.mcmembership.bukkit;

import io.github.mcengine.mclibs.api.account.AccountTypes;
import io.github.mcnaberius.mcmembership.common.MCMembershipProvider;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Keeps the membership cache warm for the player binding.
 * <p>
 * A player's memberships belong to the player under the account type
 * {@value #ACCOUNT_TYPE}, keyed by the player UUID. Join and quit are the only
 * transitions that change which accounts are online, so this listener warms the
 * cache on the way in and evicts it on the way out. A profession change keeps
 * the same player, so it needs no handling here.
 * </p>
 */
public class MCMembershipPlayerListener implements Listener {

    /**
     * Account type used to key memberships to a player account.
     * Alias of {@link AccountTypes#PLAYER}.
     */
    public static final String ACCOUNT_TYPE = AccountTypes.PLAYER;

    private final MCMembershipProvider provider;

    /**
     * Creates the listener.
     *
     * @param provider the membership provider whose cache is warmed and evicted
     */
    public MCMembershipPlayerListener(MCMembershipProvider provider) {
        this.provider = provider;
    }

    /**
     * Warms the membership cache for a joining player.
     *
     * @param event the join transition
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        String player = event.getPlayer().getUniqueId().toString();
        // Another server may have changed them since they were read here.
        provider.invalidateCache(ACCOUNT_TYPE, player);
        provider.getAccountMemberships(ACCOUNT_TYPE, player);
    }

    /**
     * Evicts the membership cache for a leaving player.
     *
     * @param event the quit transition
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        provider.invalidateCache(ACCOUNT_TYPE, event.getPlayer().getUniqueId().toString());
    }
}
