package io.github.mcnaberius.mcmembership.api.model;

import java.time.Instant;

/**
 * A title that memberships are made of. A membership refers to the {@code id}, so a title keeps its
 * holders when it is renamed.
 *
 * @param id          never changes
 * @param name        unique, lower-case snake_case, at most 50 characters; may be renamed
 * @param displayName what players read
 * @param texture     the base64 head texture, or {@code null} for the default one
 * @param createdAt   when it was made
 */
public record Title(
    String id,
    String name,
    String displayName,
    String texture,
    Instant createdAt
) {}
