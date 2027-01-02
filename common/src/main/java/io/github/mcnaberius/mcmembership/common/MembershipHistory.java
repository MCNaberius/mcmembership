package io.github.mcnaberius.mcmembership.common;

import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.api.model.MembershipReceipt;
import io.github.mcnaberius.mcmembership.api.model.ReceiptCount;
import io.github.mcnaberius.mcmembership.api.model.ReceiptFilter;
import io.github.mcnaberius.mcmembership.api.model.Title;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/** Reads when and how often accounts got titles. */
public final class MembershipHistory {

    private final IMembershipDatabase database;

    private final Titles titles;

    /**
     * @param database where the history is kept
     * @param titles   finds a title by name
     */
    public MembershipHistory(IMembershipDatabase database, Titles titles) {
        this.database = Objects.requireNonNull(database, "database");
        this.titles = Objects.requireNonNull(titles, "titles");
    }

    /**
     * @param accountType the account type; null for every account
     * @param accountUuid the account UUID; null for every account
     * @param title       the title name; null or blank for every title
     * @param limit       the most rows to answer
     * @return each time, the newest first
     */
    public CompletableFuture<List<MembershipReceipt>> receipts(String accountType, String accountUuid, String title,
                                                               int limit) {
        return filtered(accountType, accountUuid, title, limit, this.database::getReceipts);
    }

    /**
     * @param accountType the account type; null for every account
     * @param accountUuid the account UUID; null for every account
     * @param title       the title name; null or blank for every title
     * @param limit       the most rows to answer
     * @return how many times, the most first
     */
    public CompletableFuture<List<ReceiptCount>> counts(String accountType, String accountUuid, String title,
                                                        int limit) {
        return filtered(accountType, accountUuid, title, limit, this.database::countReceipts);
    }

    private <T> CompletableFuture<T> filtered(String accountType, String accountUuid, String title, int limit,
                                              Function<ReceiptFilter, CompletableFuture<T>> read) {
        CompletableFuture<String> titleId = title == null || title.isBlank() ? CompletableFuture.completedFuture(null)
                : this.titles.require(title).thenApply(Title::id);
        return titleId.thenCompose(id -> read.apply(new ReceiptFilter(accountType, accountUuid, id, limit)));
    }
}
