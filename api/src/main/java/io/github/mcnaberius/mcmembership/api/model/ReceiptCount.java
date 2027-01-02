package io.github.mcnaberius.mcmembership.api.model;

import java.time.Instant;

/**
 * How many times an account got a title.
 *
 * @param title   the name of the title as it is now, or the last one of a title that was deleted
 * @param times   how many times
 * @param firstAt the first time
 * @param lastAt  the last time
 */
public record ReceiptCount(
    String accountType,
    String accountUuid,
    String titleId,
    String title,
    long times,
    Instant firstAt,
    Instant lastAt
) {}
