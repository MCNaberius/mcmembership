package io.github.mcnaberius.mcmembership.common;

import io.github.mcengine.mclibs.api.agent.AgentAccess;
import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcnaberius.mcmembership.api.account.MembershipAccountSource;
import io.github.mcnaberius.mcmembership.api.model.Membership;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The whole API of MCMembership, for other plugins and for MCMembership's own
 * command, listener and AI tools. The plugin registers it with Bukkit's
 * {@code ServicesManager} under this class when it enables and unregisters it
 * when it disables.
 * <p>
 * This file only declares and documents the API: each function calls the class
 * that does the work.
 * <p>
 * Every function may be called on any thread, a game thread included, and none
 * blocks. A future from the database completes on a background thread, so go
 * back through a scheduler before you touch a player or an inventory. A future
 * answered from memory is already complete. A database or central server
 * failure completes the future with an exception. No argument may be
 * {@code null} unless its description says so.
 * <p>
 * A membership is keyed by an account type and an account UUID. The type is
 * free text in lower-case snake_case, at most 50 characters, and the UUID must
 * parse as a UUID, so a clan or guild plugin keeps its own memberships here
 * under its own type. The SQL backends refuse anything else.
 */
public final class MCMembershipProvider {

    private final MembershipCache cache;

    private final MembershipChanges changes;

    private final MembershipAccountSource accounts;

    private final AgentAccess agents;

    /**
     * MCMembership builds the only provider. Other plugins load it from the {@code ServicesManager}.
     *
     * @param cache    the active memberships in memory
     * @param changes  grants and revokes
     * @param accounts which account a player's memberships belong to
     * @param agents   the {@code agents} block of config.yml
     */
    public MCMembershipProvider(MembershipCache cache, MembershipChanges changes, MembershipAccountSource accounts,
                                AgentAccess agents) {
        this.cache = Objects.requireNonNull(cache, "cache");
        this.changes = Objects.requireNonNull(changes, "changes");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.agents = Objects.requireNonNull(agents, "agents");
    }

    /**
     * @return the account type a player's memberships are kept under, {@code player}
     */
    public String accountType() {
        return accounts.accountType();
    }

    /**
     * @return whether {@link #accountUuid(UUID)} can be answered now
     */
    public boolean accountsReady() {
        return accounts.isReady();
    }

    /**
     * Gets the account UUID a player's memberships are kept under.
     *
     * @param playerUuid the player, possibly {@code null}
     * @return a future with the account UUID, or empty when the player has no account
     */
    public CompletableFuture<Optional<UUID>> accountUuid(UUID playerUuid) {
        return accounts.accountUuid(playerUuid);
    }

    /**
     * Gets the memberships of an account that have not expired. The answer comes
     * from memory when the account was read before; otherwise the database is read.
     *
     * @param accountType the account type
     * @param accountUuid the account UUID as text
     * @return a future with the active memberships, empty when the account has none.
     *         It fails when the database cannot be read, and on the SQL backends when
     *         the account type or UUID is malformed
     */
    public CompletableFuture<List<Membership>> getAccountMemberships(String accountType, String accountUuid) {
        return cache.get(accountType, accountUuid);
    }

    /**
     * Grants a membership, or replaces the expiry of one the account already has.
     *
     * @param accountType the account type
     * @param accountUuid the account UUID as text
     * @param type        the membership type, such as {@code vip}
     * @param endedTime   when it expires, or {@code null} when it never does
     * @return a future with the saved membership. It fails when the database refuses the write
     */
    public CompletableFuture<Membership> grantMembership(String accountType, String accountUuid, String type,
                                                         Instant endedTime) {
        return changes.grant(accountType, accountUuid, type, endedTime);
    }

    /**
     * Revokes a membership and moves it to the archive.
     *
     * @param accountType the account type
     * @param accountUuid the account UUID as text
     * @param type        the membership type
     * @return a future that completes once it is archived. It fails when the database refuses the write
     */
    public CompletableFuture<Void> revokeMembership(String accountType, String accountUuid, String type) {
        return changes.revoke(accountType, accountUuid, type);
    }

    /**
     * Forgets the memberships of one account, so the next read asks the database.
     * Use it when something else changed the database, such as another server.
     *
     * @param accountType the account type
     * @param accountUuid the account UUID as text
     */
    public void invalidateCache(String accountType, String accountUuid) {
        cache.invalidate(accountType, accountUuid);
    }

    /**
     * Gets the {@code agents} block of config.yml as it is written.
     *
     * @return The settings; {@code global} values are not resolved.
     */
    public AgentsSettings getAgentsSettings() {
        return agents.settings();
    }

    /**
     * Gets the model the agent work of this plugin runs on: {@code agents.text}, or the one of
     * MCAgents when it is {@code global}.
     *
     * @return The model, blank when it is global and MCAgents has none.
     */
    public String getAgentsModel() {
        return agents.model(Modality.TEXT);
    }

    /**
     * Gets the OpenRouter API key the agent work of this plugin spends: {@code agents.token}, or the
     * one of MCAgents when it is {@code global}. Never log or show it.
     *
     * @return The key, blank when it is global and MCAgents has none.
     */
    public String getAgentsToken() {
        return agents.token();
    }
}
