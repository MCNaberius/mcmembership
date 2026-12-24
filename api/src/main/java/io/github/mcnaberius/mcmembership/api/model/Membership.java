package io.github.mcnaberius.mcmembership.api.model;

import java.time.Instant;

/**
 * Represents a membership record in the database.
 */
public record Membership(
    String accountType,
    String accountUuid,
    String type,
    Instant endedTime,
    Instant updatedAt
) {}
