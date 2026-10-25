package io.github.mcpaimon.mcagents.api.model;

import java.time.Instant;

/**
 * Test fixture: the MCAgents {@code AIAccount} record at its real name.
 */
public record AIAccount(
    String accountType,
    String accountUuid,
    int platformId,
    String token,
    Instant createdAt,
    Instant updatedAt
) {}
