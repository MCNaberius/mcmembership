package io.github.mcnaberius.tools;

import io.github.mcnaberius.api.model.Membership;

import java.time.Clock;
import java.util.List;
import java.util.Map;

/**
 * {@code get_my_memberships} — lists the calling player's own active
 * memberships, each with when it expires.
 * <p>
 * Read-only, and for normal players: it takes no arguments and always answers
 * about the caller's own account (their active identity where MCIdentity is
 * installed, their player account where it is not).
 * </p>
 */
public final class GetMyMembershipsTool extends AbstractMembershipTool {

    /**
     * @param port the plugin-side data access
     */
    public GetMyMembershipsTool(MembershipToolPort port) {
        this(port, Clock.systemUTC());
    }

    /**
     * @param port  the plugin-side data access
     * @param clock the clock expiry is measured against
     */
    public GetMyMembershipsTool(MembershipToolPort port, Clock clock) {
        super(port, clock);
    }

    @Override
    public String getName() {
        return "get_my_memberships";
    }

    @Override
    public String getDescription() {
        return "Lists the calling player's own active memberships (ranks, subscriptions and titles "
                + "such as vip or champion) and when each one expires. Takes no arguments and only "
                + "ever reports the caller's own memberships. Read-only.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\": \"object\", \"properties\": {}, \"required\": []}";
    }

    @Override
    String answer(Map<String, Object> arguments, String accountType, List<Membership> active) {
        if (active.isEmpty()) {
            return "You have no active memberships on your " + accountType + " account.";
        }
        StringBuilder out = new StringBuilder("Active memberships on your ")
                .append(accountType).append(" account (").append(active.size()).append("):");
        for (Membership membership : active) {
            out.append("\n- ").append(membership.type()).append(": ").append(expiry(membership));
        }
        return out.toString();
    }
}
