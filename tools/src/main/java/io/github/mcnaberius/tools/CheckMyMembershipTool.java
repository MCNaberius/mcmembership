package io.github.mcnaberius.tools;

import io.github.mcnaberius.api.model.Membership;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * {@code check_my_membership} — answers whether the calling player's own
 * account holds one membership type, and when it expires.
 * <p>
 * Read-only, and for normal players: the only argument is the membership type,
 * never a player or account, so the answer is always about the caller.
 * </p>
 */
public final class CheckMyMembershipTool extends AbstractMembershipTool {

    /**
     * The argument naming the membership type to check.
     */
    static final String TYPE_ARGUMENT = "type";

    /**
     * @param port the plugin-side data access
     */
    public CheckMyMembershipTool(MembershipToolPort port) {
        this(port, Clock.systemUTC());
    }

    /**
     * @param port  the plugin-side data access
     * @param clock the clock expiry is measured against
     */
    public CheckMyMembershipTool(MembershipToolPort port, Clock clock) {
        super(port, clock);
    }

    @Override
    public String getName() {
        return "check_my_membership";
    }

    @Override
    public String getDescription() {
        return "Checks whether the calling player currently holds one membership type (for example "
                + "vip, mvp or a title such as champion) and, if so, when it expires. Only ever checks "
                + "the caller's own memberships. Read-only.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\": \"object\", \"properties\": {"
                + "\"type\": {\"type\": \"string\", \"description\": "
                + "\"The membership type to check, for example vip. Matched case-insensitively.\"}"
                + "}, \"required\": [\"type\"]}";
    }

    @Override
    Optional<String> validate(Map<String, Object> arguments) {
        return type(arguments).isEmpty()
                ? Optional.of("Error: Missing 'type'. Name the membership type to check, for example vip.")
                : Optional.empty();
    }

    @Override
    String answer(Map<String, Object> arguments, String accountType, List<Membership> active) {
        String type = type(arguments).orElseThrow();
        Optional<Membership> match = active.stream()
                .filter(m -> m.type().equalsIgnoreCase(type))
                .findFirst();
        if (match.isPresent()) {
            return "Yes. Your " + accountType + " account has an active '" + match.get().type()
                    + "' membership: " + expiry(match.get()) + ".";
        }
        String others = active.isEmpty()
                ? "It has no active memberships."
                : "Its active memberships are: "
                        + active.stream().map(Membership::type).collect(Collectors.joining(", ")) + ".";
        return "No. Your " + accountType + " account has no active '" + type + "' membership. " + others;
    }

    private static Optional<String> type(Map<String, Object> arguments) {
        Object raw = arguments.get(TYPE_ARGUMENT);
        if (raw == null) {
            return Optional.empty();
        }
        String type = String.valueOf(raw).strip();
        return type.isEmpty() ? Optional.empty() : Optional.of(type);
    }
}
