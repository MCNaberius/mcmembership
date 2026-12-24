package io.github.mcnaberius.mcmembership.api.account;

import io.github.mcengine.mclibs.api.account.AccountTypes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the player account binding MCMembership ships.
 * <p>
 * The account type it answers with, and the account UUID it resolves, are the
 * contract every caller downstream depends on.
 * </p>
 */
class MembershipAccountSourceTest {

    @Test
    @DisplayName("The player binding keys memberships to the player UUID")
    void testPlayerBindingKeysToThePlayer() {
        UUID playerUuid = UUID.randomUUID();
        MembershipAccountSource accounts = MembershipAccountSource.players();

        assertEquals(AccountTypes.PLAYER, accounts.accountType());
        assertEquals(Optional.of(playerUuid), accounts.accountUuid(playerUuid).join(),
                "the account is the player itself, whatever profession is worn");
    }

    @Test
    @DisplayName("The player binding needs nothing to come up, so it is always ready")
    void testPlayerBindingIsAlwaysReady() {
        assertTrue(MembershipAccountSource.players().isReady());
    }

    @Test
    @DisplayName("The player binding degrades to empty rather than throwing on a null player")
    void testPlayerBindingDegradesOnNull() {
        assertEquals(Optional.empty(), MembershipAccountSource.players().accountUuid(null).join());
    }
}
