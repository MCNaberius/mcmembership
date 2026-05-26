package io.github.mcnaberius.common;

import io.github.mcnaberius.api.database.IMembershipDatabase;
import io.github.mcnaberius.api.model.Membership;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Provides the main workflow integration for the Membership system, acting as the primary API provider.
 */
public class MCMembershipProvider {

    /**
     * The central manager for caching and high-level membership operations.
     */
    private final MCMembershipManager manager;

    /**
     * The database interface for data retrieval and storage.
     */
    private final IMembershipDatabase database;

    /**
     * Constructs a new MCMembershipProvider instance.
     *
     * @param manager  The manager handling core membership caching and processing.
     * @param database The database implementation.
     */
    public MCMembershipProvider(MCMembershipManager manager, IMembershipDatabase database) {
        this.manager = manager;
        this.database = database;
    }

    /**
     * Checks if the specified account has an active membership of the given type.
     *
     * @param accountType The account type.
     * @param accountUuid The account UUID.
     * @param type        The membership type.
     * @return A CompletableFuture resolving to true if valid, false otherwise.
     */
    public CompletableFuture<Boolean> hasActiveMembership(String accountType, String accountUuid, String type) {
        return this.manager.fetchAccountMemberships(accountType, accountUuid).thenApply(memberships -> 
            memberships.stream().anyMatch(m -> m.type().equalsIgnoreCase(type))
        );
    }

    /**
     * Grants or extends a membership.
     *
     * @param accountType The account type.
     * @param accountUuid The account UUID.
     * @param type        The membership type.
     * @param endedTime   The expiration time.
     * @return A CompletableFuture with the updated Membership.
     */
    public CompletableFuture<Membership> grantMembership(String accountType, String accountUuid, String type, Instant endedTime) {
        return this.manager.grantMembership(accountType, accountUuid, type, endedTime);
    }
    
    /**
     * Retrieves all active memberships for an account.
     * * @param accountType The account type.
     * @param accountUuid The account UUID.
     * @return A CompletableFuture containing a list of active Memberships.
     */
    public CompletableFuture<List<Membership>> getAccountMemberships(String accountType, String accountUuid) {
        return this.manager.fetchAccountMemberships(accountType, accountUuid);
    }

    /**
     * Revokes a membership and moves it to the archive.
     * * @param accountType The account type.
     * @param accountUuid The account UUID.
     * @param type        The membership type.
     * @return A CompletableFuture representing the execution of the revoke action.
     */
    public CompletableFuture<Void> revokeMembership(String accountType, String accountUuid, String type) {
        return this.manager.revokeMembership(accountType, accountUuid, type);
    }

    /**
     * Shuts down the provider and database safely.
     * * @return A CompletableFuture representing the shutdown task.
     */
    public CompletableFuture<Void> shutdown() {
        this.manager.clearCache();
        return this.database.close();
    }
}
