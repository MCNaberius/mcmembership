package io.github.mcnaberius.api.identity;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Read-only view of the player's active identity, expressed in plain Java types.
 * <p>
 * Memberships are keyed to identities rather than to raw player accounts, so the
 * plugin needs to know which identity a player currently has equipped. This
 * contract carries no MCIdentity type: the implementation resolves the live
 * plugin reflectively, which keeps MCIdentity out of the compile classpath
 * entirely and lets a single build run against any compatible core release.
 * </p>
 */
public interface IdentitySource {

    /**
     * Reports whether the identity system is initialised and able to answer
     * lookups. A server that is still booting, or a core plugin whose database
     * has not come up, answers {@code false}.
     *
     * @return {@code true} when {@link #activeIdentity(UUID)} can be served
     */
    boolean isReady();

    /**
     * Resolves the identity a player currently has equipped.
     *
     * @param playerUuid the player to look up
     * @return a future completing with the active identity UUID, or an empty
     *         optional when the player has no identity equipped
     */
    CompletableFuture<Optional<UUID>> activeIdentity(UUID playerUuid);

    /**
     * A source that answers "no identity system" to everything.
     * <p>
     * Used when the core plugin is missing or exposes an incompatible surface,
     * so callers degrade to an empty result instead of branching on {@code null}
     * or failing on the server thread.
     * </p>
     *
     * @return a permanently unavailable source
     */
    static IdentitySource unavailable() {
        return new IdentitySource() {
            @Override
            public boolean isReady() {
                return false;
            }

            @Override
            public CompletableFuture<Optional<UUID>> activeIdentity(UUID playerUuid) {
                return CompletableFuture.completedFuture(Optional.empty());
            }
        };
    }
}
