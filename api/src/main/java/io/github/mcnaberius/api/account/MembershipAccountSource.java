package io.github.mcnaberius.api.account;

import io.github.mcnaberius.api.identity.IdentitySource;
import io.github.mcnaberius.api.model.AccountTypes;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Resolves the membership account a player's memberships belong to.
 * <p>
 * A membership is keyed by an account type plus an account UUID, and which pair
 * a given player maps to depends on what is installed on the server. With
 * MCIdentity present the account is the player's active identity
 * ({@link AccountTypes#IDENTITY}); without it the account is the player
 * ({@link AccountTypes#PLAYER}). This contract is the one place that difference
 * lives: the binding is chosen once at enable time and everything downstream
 * reads the type off the source it was handed.
 * </p>
 * <p>
 * That is what keeps the "never enumerate account types" rule intact. Callers
 * do not test which binding is active, and a consumer that supplies its own
 * source — a clan plugin resolving a clan UUID, say — works through exactly the
 * same path as the two bindings shipped here.
 * </p>
 */
public interface MembershipAccountSource {

    /**
     * The account type every account resolved by this source is keyed under.
     * <p>
     * Constant for the lifetime of the source, so it is safe to read once and
     * carry alongside the account UUID.
     * </p>
     *
     * @return the account type, never {@code null}
     */
    String accountType();

    /**
     * Reports whether accounts can currently be resolved. A binding that depends
     * on another plugin answers {@code false} while that plugin is still coming
     * up; a binding that needs nothing is always ready.
     *
     * @return {@code true} when {@link #accountUuid(UUID)} can be served
     */
    boolean isReady();

    /**
     * Resolves the account UUID a player's memberships are keyed by.
     *
     * @param playerUuid the player to resolve an account for
     * @return a future completing with the account UUID, or an empty optional
     *         when the player currently has no account under this binding
     */
    CompletableFuture<Optional<UUID>> accountUuid(UUID playerUuid);

    /**
     * The binding used when no identity system is available: a player's
     * memberships belong to the player, keyed by the player UUID under
     * {@link AccountTypes#PLAYER}.
     * <p>
     * Nothing has to come up for this to work, so it is always ready and always
     * resolves — which is why it is also the fallback when an installed identity
     * system cannot be bound.
     * </p>
     *
     * @return a source keying memberships to player accounts
     */
    static MembershipAccountSource players() {
        return new MembershipAccountSource() {
            @Override
            public String accountType() {
                return AccountTypes.PLAYER;
            }

            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public CompletableFuture<Optional<UUID>> accountUuid(UUID playerUuid) {
                return CompletableFuture.completedFuture(Optional.ofNullable(playerUuid));
            }
        };
    }

    /**
     * The binding used when an identity system is available: a player's
     * memberships belong to the identity they currently have equipped, keyed by
     * the identity UUID under {@link AccountTypes#IDENTITY}.
     * <p>
     * A player with no identity equipped has no account, so
     * {@link #accountUuid(UUID)} completes empty — the caller reports that
     * rather than falling back to the player, because silently mixing the two
     * bindings would show one identity the memberships of another.
     * </p>
     *
     * @param identities the identity lookup to delegate to
     * @return a source keying memberships to identity accounts
     * @throws NullPointerException if {@code identities} is {@code null}
     */
    static MembershipAccountSource identities(IdentitySource identities) {
        Objects.requireNonNull(identities, "identities");
        return new MembershipAccountSource() {
            @Override
            public String accountType() {
                return AccountTypes.IDENTITY;
            }

            @Override
            public boolean isReady() {
                return identities.isReady();
            }

            @Override
            public CompletableFuture<Optional<UUID>> accountUuid(UUID playerUuid) {
                return identities.activeIdentity(playerUuid);
            }
        };
    }
}
