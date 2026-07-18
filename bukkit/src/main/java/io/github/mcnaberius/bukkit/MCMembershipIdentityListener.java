package io.github.mcnaberius.bukkit;

import io.github.mcnaberius.api.model.AccountTypes;
import io.github.mcnaberius.common.MCMembershipManager;
import io.github.mcnaberius.common.MCMembershipProvider;
import io.github.mcoriax.mcidentity.bukkit.event.MCIdentityEquipEvent;
import io.github.mcoriax.mcidentity.bukkit.event.MCIdentityUnequipEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.UUID;

/**
 * Bridges MCMembership to MCIdentity.
 * <p>
 * MCIdentity treats every identity as a separate account, so membership data is
 * keyed by the <em>identity</em> UUID (never the player UUID) under the account
 * type {@value #ACCOUNT_TYPE}. This listener warms an identity's membership
 * cache when it is equipped and evicts it when it is unequipped, mirroring the
 * "load on equip, unload on unequip" contract from the MCIdentity API guide.
 * </p>
 */
public class MCMembershipIdentityListener implements Listener {

    /**
     * Account type used to key memberships to an MCIdentity identity.
     * Alias of {@link AccountTypes#IDENTITY}, kept for source compatibility.
     */
    public static final String ACCOUNT_TYPE = AccountTypes.IDENTITY;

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
     * @param provider the membership provider used to load an identity's memberships
     * @param manager  the membership manager used to evict cached entries
     */
    public MCMembershipIdentityListener(MCMembershipProvider provider, MCMembershipManager manager) {
        this.provider = provider;
        this.manager = manager;
    }

    /**
     * Warms the membership cache for the identity a player just equipped.
     *
     * @param event the equip event carrying the identity UUID
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onIdentityEquip(MCIdentityEquipEvent event) {
        UUID identityUuid = event.getIdentityUuid();
        // Bind the data to the identity, not the human behind it.
        provider.getAccountMemberships(ACCOUNT_TYPE, identityUuid.toString());
    }

    /**
     * Evicts the membership cache for the identity a player just unequipped.
     *
     * @param event the unequip event carrying the identity UUID
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onIdentityUnequip(MCIdentityUnequipEvent event) {
        UUID identityUuid = event.getIdentityUuid();
        manager.invalidateCache(ACCOUNT_TYPE, identityUuid.toString());
    }
}
