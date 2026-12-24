package io.github.mcnaberius.mcmembership.api.database;

import io.github.mcnaberius.mcmembership.api.model.Membership;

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
     * Adds a new membership or updates an existing one.
     * @param accountType The type of the account (e.g., player, guild).
     * @param accountUuid The unique identifier for the account.
     * @param type        The type of membership.
     * @param endedTime   The expiration time of the membership, or null if permanent.
     * @return A CompletableFuture containing the saved Membership.
     */
    CompletableFuture<Membership> addOrUpdateMembership(String accountType, String accountUuid, String type, java.time.Instant endedTime);

    /**
     * Retrieves a specific membership for an account.
     * @param accountType The type of the account.
     * @param accountUuid The unique identifier for the account.
     * @param type        The type of membership.
     * @return A CompletableFuture containing an Optional Membership.
     */
    CompletableFuture<Optional<Membership>> getMembership(String accountType, String accountUuid, String type);

    /**
     * Retrieves all active memberships for a specific account.
     * @param accountType The type of the account.
     * @param accountUuid The unique identifier for the account.
     * @return A CompletableFuture containing a list of Memberships.
     */
    CompletableFuture<List<Membership>> getActiveMemberships(String accountType, String accountUuid);

    /**
     * Moves a membership to the archived table and removes it from active.
     * @param accountType The type of the account.
     * @param accountUuid The unique identifier for the account.
     * @param type        The type of membership.
     * @return A CompletableFuture representing the archive task.
     */
    CompletableFuture<Void> archiveMembership(String accountType, String accountUuid, String type);
}
