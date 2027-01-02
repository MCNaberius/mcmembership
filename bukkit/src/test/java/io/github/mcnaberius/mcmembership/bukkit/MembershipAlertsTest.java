package io.github.mcnaberius.mcmembership.bukkit;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import io.github.mcengine.mclibs.bukkit.message.PlayerAlerts;
import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.Title;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MembershipAlertsTest {

    private static final UUID PLAYER = new UUID(1, 2);

    private final PlayerAlerts sent = mock(PlayerAlerts.class);
    private final MembershipAlerts alerts = new MembershipAlerts("player", this.sent);
    private final Title title = new Title("id", "zombie_slayer", "Zombie Slayer", null, Instant.EPOCH);

    @Test
    void aPlayerIsToldWhatTheyGotAndLost() {
        this.alerts.granted(membership("player"), this.title);
        verify(this.sent).good(PLAYER, "title_received", "You have the title Zombie Slayer, permanent.");
        this.alerts.revoked("player", PLAYER.toString(), this.title);
        verify(this.sent).warning(PLAYER, "title_ended", "Your title Zombie Slayer was taken away.");
        this.alerts.expired(membership("player"), this.title);
        verify(this.sent).warning(PLAYER, "title_ended", "Your title Zombie Slayer has ended.");
    }

    @Test
    void aClanIsNotAPlayer() {
        this.alerts.granted(membership("clan"), this.title);
        this.alerts.expired(membership("clan"), this.title);
        this.alerts.revoked("clan", PLAYER.toString(), this.title);
        verifyNoMoreInteractions(this.sent);
    }

    private static Membership membership(String accountType) {
        return new Membership(accountType, PLAYER.toString(), "id", "zombie_slayer", null, Instant.EPOCH);
    }
}
