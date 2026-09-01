package io.github.mcnaberius.api.account;

import io.github.mcnaberius.api.identity.IdentitySource;
import io.github.mcnaberius.api.model.AccountTypes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the two account bindings MCMembership ships.
 * <p>
 * Which one is installed is what "MCIdentity is optional" means at runtime, so
 * the account type each answers with, and the account UUID each resolves, are
 * the contract every caller downstream depends on.
 * </p>
 */
class MembershipAccountSourceTest {

    /** An identity source that always answers with the same identity. */
    private static IdentitySource identitySource(UUID identityUuid, boolean ready) {
        return new IdentitySource() {
            @Override
            public boolean isReady() {
                return ready;
            }

            @Override
            public CompletableFuture<Optional<UUID>> activeIdentity(UUID playerUuid) {
                return CompletableFuture.completedFuture(Optional.ofNullable(identityUuid));
            }
        };
    }

    @Test
    @DisplayName("The player binding keys memberships to the player UUID")
    void testPlayerBindingKeysToThePlayer() {
        UUID playerUuid = UUID.randomUUID();
        MembershipAccountSource accounts = MembershipAccountSource.players();

        assertEquals(AccountTypes.PLAYER, accounts.accountType());
        assertEquals(Optional.of(playerUuid), accounts.accountUuid(playerUuid).join(),
                "without an identity system the account is the player itself");
    }

    @Test
    @DisplayName("The player binding needs nothing to come up, so it is always ready")
    void testPlayerBindingIsAlwaysReady() {
        // This is what makes it usable as the fallback when an installed
        // identity system cannot be bound: it can never be the thing that fails.
        assertTrue(MembershipAccountSource.players().isReady());
    }

    @Test
    @DisplayName("The player binding degrades to empty rather than throwing on a null player")
    void testPlayerBindingDegradesOnNull() {
        assertEquals(Optional.empty(), MembershipAccountSource.players().accountUuid(null).join());
    }

    @Test
    @DisplayName("The identity binding keys memberships to the active identity, not the player")
    void testIdentityBindingKeysToTheIdentity() {
        UUID playerUuid = UUID.randomUUID();
        UUID identityUuid = UUID.randomUUID();
        MembershipAccountSource accounts =
                MembershipAccountSource.identities(identitySource(identityUuid, true));

        assertEquals(AccountTypes.IDENTITY, accounts.accountType());
        assertEquals(Optional.of(identityUuid), accounts.accountUuid(playerUuid).join(),
                "the account is the equipped identity, never the human behind it");
    }

    @Test
    @DisplayName("The identity binding reports readiness from the identity system")
    void testIdentityBindingTracksReadiness() {
        assertFalse(MembershipAccountSource.identities(identitySource(null, false)).isReady());
        assertTrue(MembershipAccountSource.identities(identitySource(null, true)).isReady());
    }

    @Test
    @DisplayName("A player with no identity equipped has no account, and does not fall back to the player")
    void testIdentityBindingDoesNotFallBackToThePlayer() {
        // Falling back here would show one identity the memberships of another,
        // so the empty result has to survive all the way to the caller.
        UUID playerUuid = UUID.randomUUID();
        MembershipAccountSource accounts =
                MembershipAccountSource.identities(identitySource(null, true));

        assertEquals(Optional.empty(), accounts.accountUuid(playerUuid).join());
    }

    @Test
    @DisplayName("An unavailable identity system yields an account source that resolves nothing")
    void testIdentityBindingOverAnUnavailableSource() {
        MembershipAccountSource accounts =
                MembershipAccountSource.identities(IdentitySource.unavailable());

        assertEquals(AccountTypes.IDENTITY, accounts.accountType());
        assertFalse(accounts.isReady());
        assertEquals(Optional.empty(), accounts.accountUuid(UUID.randomUUID()).join());
    }

    @Test
    @DisplayName("The identity binding refuses a null identity source rather than failing later")
    void testIdentityBindingRejectsNull() {
        assertThrows(NullPointerException.class, () -> MembershipAccountSource.identities(null));
    }

    @Test
    @DisplayName("The two shipped bindings never collide on an account type")
    void testBindingsAreDistinct() {
        assertNotEquals(AccountTypes.IDENTITY, AccountTypes.PLAYER,
                "identity and player memberships must be separate accounts");
    }
}
