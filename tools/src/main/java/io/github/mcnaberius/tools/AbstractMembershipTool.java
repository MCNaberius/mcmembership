package io.github.mcnaberius.tools;

import io.github.mcnaberius.api.model.Membership;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Shared caller check, lookup and wording for the membership tools.
 * <p>
 * Every tool here is read-only and answers about the caller's own account only,
 * so no OP or permission check applies — but the caller must be an online
 * player, and anything else fails closed with {@link #NOT_A_PLAYER}. No tool
 * takes a player or account argument, so one player can never read another's
 * memberships.
 * </p>
 */
abstract class AbstractMembershipTool implements PluginTool {

    /**
     * Returned when the caller is not an online, in-game player.
     */
    static final String NOT_A_PLAYER =
            "Error: Membership tools are only available to an in-game player.";

    /**
     * Returned when the lookup itself failed.
     */
    static final String LOOKUP_FAILED =
            "Error: Could not load your memberships. Try again later.";

    /**
     * The MCAgents category every membership tool is listed under.
     */
    static final String CATEGORY = "membership";

    private final MembershipToolPort port;

    private final Clock clock;

    /**
     * @param port  the plugin-side data access
     * @param clock the clock expiry is measured against
     */
    AbstractMembershipTool(MembershipToolPort port, Clock clock) {
        this.port = Objects.requireNonNull(port, "port");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public List<String> getCategories() {
        return List.of(CATEGORY);
    }

    @Override
    public final CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        Optional<UUID> player = caller == null || !caller.isPlayer() ? Optional.empty() : caller.playerUuid();
        if (player.isEmpty() || !port.isOnlinePlayer(player.get())) {
            return CompletableFuture.completedFuture(NOT_A_PLAYER);
        }

        Optional<String> invalid = validate(args);
        if (invalid.isPresent()) {
            return CompletableFuture.completedFuture(invalid.get());
        }

        CompletableFuture<MembershipToolPort.Snapshot> lookup;
        try {
            lookup = port.memberships(player.get());
        } catch (RuntimeException e) {
            return CompletableFuture.completedFuture(LOOKUP_FAILED);
        }
        return lookup.thenApply(snapshot -> switch (snapshot.status()) {
                    case NOT_READY -> "Error: The " + snapshot.accountType()
                            + " system is not ready yet. Try again in a moment.";
                    case NO_ACCOUNT -> "You have no active " + snapshot.accountType()
                            + ", so you have no memberships right now. Memberships belong to your "
                            + snapshot.accountType() + ", so activate one first.";
                    case OK -> answer(args, snapshot.accountType(), active(snapshot.memberships()));
                })
                .exceptionally(failure -> LOOKUP_FAILED);
    }

    /**
     * Checks the arguments before any lookup runs.
     *
     * @param arguments the call's arguments
     * @return an error string to return as is, or empty when the arguments are fine
     */
    Optional<String> validate(Map<String, Object> arguments) {
        return Optional.empty();
    }

    /**
     * Words the answer for a loaded account.
     *
     * @param arguments   the call's arguments
     * @param accountType the membership account type, for the wording
     * @param active      the account's unexpired memberships, sorted by type
     * @return the text for the AI
     */
    abstract String answer(Map<String, Object> arguments, String accountType, List<Membership> active);

    /**
     * Drops anything already expired — the cache only prunes on a schedule — and
     * sorts by type so answers are stable.
     */
    private List<Membership> active(List<Membership> memberships) {
        Instant now = clock.instant();
        return memberships.stream()
                .filter(m -> m.type() != null)
                .filter(m -> m.endedTime() == null || m.endedTime().isAfter(now))
                .sorted(Comparator.comparing(m -> m.type().toLowerCase(java.util.Locale.ROOT)))
                .toList();
    }

    /**
     * Describes when a membership ends.
     *
     * @param membership the membership
     * @return for example {@code "expires 2026-11-01T00:00:00Z (in 6d 3h)"} or {@code "permanent (never expires)"}
     */
    final String expiry(Membership membership) {
        Instant ended = membership.endedTime();
        if (ended == null) {
            return "permanent (never expires)";
        }
        return "expires " + DateTimeFormatter.ISO_INSTANT.format(ended)
                + " (in " + remaining(Duration.between(clock.instant(), ended)) + ")";
    }

    /**
     * Formats a remaining duration as its two largest units.
     */
    static String remaining(Duration left) {
        long minutes = Math.max(0L, left.toMinutes());
        long days = minutes / (60 * 24);
        long hours = (minutes / 60) % 24;
        long mins = minutes % 60;
        if (days > 0) {
            return days + "d " + hours + "h";
        }
        if (hours > 0) {
            return hours + "h " + mins + "m";
        }
        return Math.max(1L, mins) + "m";
    }
}
