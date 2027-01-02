package io.github.mcnaberius.mcmembership.api.database;

import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.MembershipReceipt;
import io.github.mcnaberius.mcmembership.api.model.ReceiptCount;
import io.github.mcnaberius.mcmembership.api.model.ReceiptFilter;
import io.github.mcnaberius.mcmembership.api.model.Title;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Interface for the Membership Database operations.
 */
public interface IMembershipDatabase {
    
    /**
     * Initializes the database connection and creates tables if they do not exist.
     * Call it once, and wait for it, before any other call.
     * @return A CompletableFuture representing the initialization task.
     */
    CompletableFuture<Void> initialize();

    /**
     * Closes the database connection.
     * @return A CompletableFuture representing the closing task.
     */
    CompletableFuture<Void> close();

    /**
     * Gives an account a title, or replaces the expiry when it holds it already. Each call is one more time the
     * account got it, see {@link #getReceipts}.
     * @param accountType The type of the account (e.g., player, guild).
     * @param accountUuid The unique identifier for the account.
     * @param title       The title, which exists.
     * @param endedTime   The expiration time of the membership, or null if permanent.
     * @param givenBy     Who gives it, at most 64 characters, or null.
     * @return A CompletableFuture containing the saved Membership.
     */
    CompletableFuture<Membership> addOrUpdateMembership(String accountType, String accountUuid, Title title,
                                                        Instant endedTime, String givenBy);

    /**
     * Retrieves a specific membership for an account.
     * @param accountType The type of the account.
     * @param accountUuid The unique identifier for the account.
     * @param titleId     The id of the title.
     * @return A CompletableFuture containing an Optional Membership.
     */
    CompletableFuture<Optional<Membership>> getMembership(String accountType, String accountUuid, String titleId);

    /**
     * Retrieves all memberships of a specific account that were not ended.
     * @param accountType The type of the account.
     * @param accountUuid The unique identifier for the account.
     * @return A CompletableFuture containing a list of Memberships.
     */
    CompletableFuture<List<Membership>> getActiveMemberships(String accountType, String accountUuid);

    /**
     * Takes a membership away. The history keeps when it ended.
     * @param accountType The type of the account.
     * @param accountUuid The unique identifier for the account.
     * @param title       The title.
     * @return A CompletableFuture with false when the account did not hold it.
     */
    CompletableFuture<Boolean> revokeMembership(String accountType, String accountUuid, Title title);

    /**
     * Takes memberships away that have ended. Of several servers that ask at once, one gets each membership.
     * @param now What has ended by this time is taken away.
     * @return The memberships this call took away.
     */
    CompletableFuture<List<Membership>> expireMemberships(Instant now);

    /**
     * @return Every title.
     */
    CompletableFuture<List<Title>> getTitles();

    /**
     * @param title The new title.
     * @return False when another title has its name.
     */
    CompletableFuture<Boolean> createTitle(Title title);

    /**
     * Changes the name, display name and texture of the title with the id of {@code after}.
     * @param before The title as it was read.
     * @param after  The title as it becomes.
     * @return False when another title has the new name, or the title is gone.
     */
    CompletableFuture<Boolean> updateTitle(Title before, Title after);

    /**
     * Deletes a title nobody holds. Its history stays.
     * @param title The title.
     * @return False when an account still holds it, or it is gone.
     */
    CompletableFuture<Boolean> deleteTitle(Title title);

    /**
     * @param title The title.
     * @param limit The most rows to answer.
     * @return The memberships of the title that have not ended.
     */
    CompletableFuture<List<Membership>> getHolders(Title title, int limit);

    /**
     * @param filter Which ones.
     * @return Each time an account got a title, the newest first.
     */
    CompletableFuture<List<MembershipReceipt>> getReceipts(ReceiptFilter filter);

    /**
     * @param filter Which ones.
     * @return How many times accounts got titles, the most first.
     */
    CompletableFuture<List<ReceiptCount>> countReceipts(ReceiptFilter filter);
}
