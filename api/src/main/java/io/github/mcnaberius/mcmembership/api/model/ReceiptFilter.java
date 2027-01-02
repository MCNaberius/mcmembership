package io.github.mcnaberius.mcmembership.api.model;

/**
 * Which times an account got a title are read. What is null counts for every one.
 *
 * @param accountType the account type
 * @param accountUuid the account UUID
 * @param titleId     the id of the title
 * @param limit       the most rows to answer
 */
public record ReceiptFilter(String accountType, String accountUuid, String titleId, int limit) {}
