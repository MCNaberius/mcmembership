package io.github.mcnaberius.mcmembership.api.model;

import java.time.Instant;

/**
 * One title an account holds. {@code type} is the name of the title as it is now.
 */
public record Membership(
    String accountType,
    String accountUuid,
    String titleId,
    String type,
    Instant endedTime,
    Instant updatedAt
) {}
