package io.github.mcnaberius.mcmembership.bukkit;

import io.github.mcengine.mclibs.bukkit.message.PlayerAlerts;
import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.Title;
import io.github.mcnaberius.mcmembership.common.MembershipListener;
import io.github.mcnaberius.mcmembership.tools.EndTime;
import java.time.Instant;
import java.util.UUID;

/** Tells players in the chat which titles they got and lost. Accounts of other types have nobody to tell. */
final class MembershipAlerts implements MembershipListener {

    private final String playerType;
    private final PlayerAlerts alerts;

    /**
     * @param playerType the account type of players
     * @param alerts     shows the messages
     */
    MembershipAlerts(String playerType, PlayerAlerts alerts) {
        this.playerType = playerType;
        this.alerts = alerts;
    }

    @Override
    public void granted(Membership membership, Title title) {
        if (this.playerType.equals(membership.accountType())) {
            this.alerts.good(UUID.fromString(membership.accountUuid()), "title_received", "You have the title "
                    + title.displayName() + ", " + EndTime.describe(membership.endedTime(), Instant.now()) + ".");
        }
    }

    @Override
    public void revoked(String accountType, String accountUuid, Title title) {
        ended(accountType, accountUuid, "Your title " + title.displayName() + " was taken away.");
    }

    @Override
    public void expired(Membership membership, Title title) {
        ended(membership.accountType(), membership.accountUuid(), "Your title " + title.displayName() + " has ended.");
    }

    private void ended(String accountType, String accountUuid, String text) {
        if (this.playerType.equals(accountType)) {
            this.alerts.warning(UUID.fromString(accountUuid), "title_ended", text);
        }
    }
}
