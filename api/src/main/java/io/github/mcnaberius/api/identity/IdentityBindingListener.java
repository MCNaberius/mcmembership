package io.github.mcnaberius.api.identity;

import java.util.UUID;

/**
 * Callback for identity equip and unequip, in plain Java types.
 * <p>
 * The identity system publishes these transitions as platform events. Rather
 * than compiling against those event classes, the platform layer subscribes to
 * them reflectively and forwards the identity UUID here, so the reacting code
 * stays free of any dependency on the core plugin.
 * </p>
 */
public interface IdentityBindingListener {

    /**
     * Called after a player equips an identity.
     *
     * @param identityUuid the identity that was equipped
     */
    void onIdentityEquipped(UUID identityUuid);

    /**
     * Called after a player unequips an identity.
     *
     * @param identityUuid the identity that was unequipped
     */
    void onIdentityUnequipped(UUID identityUuid);
}
