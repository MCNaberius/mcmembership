package io.github.mcnaberius.mcmembership.api.model;

import java.time.Instant;

/**
 * One time an account got a title. It is kept for ever.
 *
 * @param title      the name of the title as it is now, or the last one of a title that was deleted
 * @param receivedAt when the account got it
 * @param endsAt     when it was to end, or null for never
 * @param endedAt    when it ended, or null while the account holds it
 * @param endReason  {@code expired}, {@code revoked}, {@code replaced} by a later time, or null while it is held
 * @param givenBy    who gave it: a player name, {@code AI for} a player UUID, {@code console} or {@code server}
 */
public record MembershipReceipt(
    String accountType,
    String accountUuid,
    String titleId,
    String title,
    Instant receivedAt,
    Instant endsAt,
    Instant endedAt,
    String endReason,
    String givenBy
) {}
