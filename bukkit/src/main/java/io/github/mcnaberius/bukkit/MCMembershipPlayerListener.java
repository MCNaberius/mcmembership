package io.github.mcnaberius.bukkit;

import io.github.mcnaberius.api.model.AccountTypes;
import io.github.mcnaberius.common.MCMembershipManager;
import io.github.mcnaberius.common.MCMembershipProvider;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Keeps the membership cache warm for the player binding.
 * <p>
 * When MCIdentity is not installed there are no identities to key memberships
 * to, so a player's memberships belong to the player under the account type
 * {@value #ACCOUNT_TYPE}. Join and quit are the transitions that correspond to
 * equip and unequip in the identity binding, so this listener mirrors
 * {@link MCMembershipIdentityListener} exactly: warm on the way in, evict on the
 * way out.
 * </p>
 * <p>
 * Only one of the two listeners is ever registered — the binding is chosen once
 * at enable time — so the cache never holds the same player under two account
 * types.
 * </p>
 */
public class MCMembershipPlayerListener implements Listener {

    /**
     * Account type used to key memberships to a player account.
     * Alias of {@link AccountTypes#PLAYER}, mirroring the identity listener.
     */
    public static final String ACCOUNT_TYPE = AccountTypes.PLAYER;

    /**
     * Primary membership API entry point, used to warm the cache.
     */
    private final MCMembershipProvider provider;

    /**
     * Manager backing the provider, used to evict cached entries.
     */
    private final MCMembershipManager manager;

    /**
     * Creates the listener.
     *
     * @param provider the membership provider used to load a player's memberships
     * @param manager  the membership manager used to evict cached entries
     */
    public MCMembershipPlayerListener(MCMembershipProvider provider, MCMembershipManager manager) {
        this.provider = provider;
        this.manager = manager;
    }

    /**
     * Warms the membership cache for a joining player.
     *
     * @param event the join transition
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        provider.getAccountMemberships(ACCOUNT_TYPE, event.getPlayer().getUniqueId().toString());
    }

    /**
     * Evicts the membership cache for a leaving player.
     *
     * @param event the quit transition
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        manager.invalidateCache(ACCOUNT_TYPE, event.getPlayer().getUniqueId().toString());
    }
}
