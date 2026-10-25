package io.github.mcnaberius.tools;

import java.util.Optional;
import java.util.UUID;

/**
 * The account an MCAgents tool call runs for, copied off MCAgents'
 * {@code AIAccount} by {@link MCAgentsToolAdapter}.
 * <p>
 * The type here is MCAgents' <em>caller</em> type ({@code player},
 * {@code server}, ...), not a membership account type: which membership account
 * a player maps to is decided by the bukkit layer's port, never by the tool.
 * </p>
 *
 * @param accountType the MCAgents caller type, may be {@code null}
 * @param accountUuid the caller's UUID as a string, may be {@code null}
 */
public record ToolCaller(String accountType, String accountUuid) {

    /**
     * The MCAgents caller type for an in-game player.
     */
    public static final String PLAYER = "player";

    /**
     * Reports whether the caller claims to be a player with a well-formed UUID.
     * Whether that player is actually online is checked separately.
     *
     * @return {@code true} for a {@code player} caller with a parseable UUID
     */
    public boolean isPlayer() {
        return PLAYER.equalsIgnoreCase(accountType) && playerUuid().isPresent();
    }

    /**
     * Parses the caller's UUID.
     *
     * @return the UUID, or empty when it is missing or malformed
     */
    public Optional<UUID> playerUuid() {
        if (accountUuid == null || accountUuid.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(accountUuid.strip()));
        } catch (IllegalArgumentException malformed) {
            return Optional.empty();
        }
    }
}
