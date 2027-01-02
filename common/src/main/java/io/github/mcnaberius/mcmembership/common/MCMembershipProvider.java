package io.github.mcnaberius.mcmembership.common;

import io.github.mcengine.mclibs.api.agent.AgentAccess;
import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcnaberius.mcmembership.api.account.MembershipAccountSource;
import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.MembershipReceipt;
import io.github.mcnaberius.mcmembership.api.model.ReceiptCount;
import io.github.mcnaberius.mcmembership.api.model.Title;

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
 * A membership is one title an account holds. Titles are made with
 * {@link #createTitle}; only an existing one can be granted, and renaming one
 * keeps its holders. A function that refuses what was asked, such as an unknown
 * or taken title name, fails its future with an {@link IllegalArgumentException}
 * whose text says why.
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

    private final Titles titles;

    private final MembershipHistory history;

    /**
     * MCMembership builds the only provider. Other plugins load it from the {@code ServicesManager}.
     *
     * @param cache    the active memberships in memory
     * @param changes  grants and revokes
     * @param accounts which account a player's memberships belong to
     * @param agents   the {@code agents} block of the settings
     * @param titles   the titles
     * @param history  when and how often titles were given
     */
    public MCMembershipProvider(MembershipCache cache, MembershipChanges changes, MembershipAccountSource accounts,
                                AgentAccess agents, Titles titles, MembershipHistory history) {
        this.cache = Objects.requireNonNull(cache, "cache");
        this.changes = Objects.requireNonNull(changes, "changes");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.agents = Objects.requireNonNull(agents, "agents");
        this.titles = Objects.requireNonNull(titles, "titles");
        this.history = Objects.requireNonNull(history, "history");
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
     * Gives an account a title, or replaces the expiry when it holds it already.
     *
     * @param accountType the account type
     * @param accountUuid the account UUID as text
     * @param type        the name of an existing title, such as {@code vip}
     * @param endedTime   when it expires, or {@code null} when it never does
     * @return a future with the saved membership. It fails when there is no title
     *         of that name or the database refuses the write
     */
    public CompletableFuture<Membership> grantMembership(String accountType, String accountUuid, String type,
                                                         Instant endedTime) {
        return changes.grant(accountType, accountUuid, type, endedTime);
    }

    /**
     * Revokes a membership. The history keeps when it ended.
     *
     * @param accountType the account type
     * @param accountUuid the account UUID as text
     * @param type        the title name
     * @return a future with {@code true} once it is taken away, {@code false} when the
     *         account did not hold it. It fails when there is no title of that name
     *         or the database refuses the write
     */
    public CompletableFuture<Boolean> revokeMembership(String accountType, String accountUuid, String type) {
        return changes.revoke(accountType, accountUuid, type);
    }

    /**
     * Takes away every membership that has ended. MCMembership does this itself on
     * a timer.
     *
     * @return a future with what this call took away
     */
    public CompletableFuture<List<Membership>> expireMemberships() {
        return changes.expire();
    }

    /**
     * Reads each time an account got a title: when, from whom, until when, and how it ended. A title given
     * again counts again, also while the account holds it.
     *
     * @param accountType the account type; {@code null} for every account
     * @param accountUuid the account UUID as text; {@code null} for every account
     * @param title       the title name; {@code null} or blank for every title
     * @param limit       the most rows to answer
     * @return a future with the newest first. It fails when there is no title of that name
     */
    public CompletableFuture<List<MembershipReceipt>> membershipHistory(String accountType, String accountUuid,
                                                                        String title, int limit) {
        return history.receipts(accountType, accountUuid, title, limit);
    }

    /**
     * Counts how many times accounts got titles, with the first and the last time.
     *
     * @param accountType the account type; {@code null} for every account
     * @param accountUuid the account UUID as text; {@code null} for every account
     * @param title       the title name; {@code null} or blank for every title
     * @param limit       the most rows to answer
     * @return a future with the most times first. It fails when there is no title of that name
     */
    public CompletableFuture<List<ReceiptCount>> membershipCounts(String accountType, String accountUuid,
                                                                  String title, int limit) {
        return history.counts(accountType, accountUuid, title, limit);
    }

    /**
     * @return a future with every title, by name
     */
    public CompletableFuture<List<Title>> listTitles() {
        return titles.list();
    }

    /**
     * @return the title names as they were last read, answered from memory
     */
    public List<String> knownTitleNames() {
        return titles.knownNames();
    }

    /**
     * @param name a title name or display name, such as {@code zombie_slayer} or {@code Zombie Slayer}
     * @return a future with the title, empty when there is none of that name
     */
    public CompletableFuture<Optional<Title>> findTitle(String name) {
        return titles.find(name);
    }

    /**
     * Makes a title.
     *
     * @param name        1 to 50 of {@code a-z}, {@code 0-9} and {@code _}
     * @param displayName what players read, at most 64 characters; {@code null} or blank for the name
     * @param texture     the base64 head texture; {@code null} or blank for the default one
     * @return a future with the title. It fails when the name is taken
     */
    public CompletableFuture<Title> createTitle(String name, String displayName, String texture) {
        return titles.create(name, displayName, texture);
    }

    /**
     * Finds a title, and makes it when there is none of that name.
     *
     * @param name        a name; anything but a-z and 0-9 becomes {@code _}
     * @param displayName what players read when it is made; blank for the name as given
     * @return the title; the future fails with an {@link IllegalArgumentException} that says why it was refused
     */
    public CompletableFuture<Title> findOrCreateTitle(String name, String displayName) {
        return this.titles.findOrCreate(name, displayName);
    }

    /**
     * Renames a title. Its holders keep it.
     *
     * @param name    the title
     * @param newName the name it gets
     * @return a future with the changed title
     */
    public CompletableFuture<Title> renameTitle(String name, String newName) {
        return titles.rename(name, newName);
    }

    /**
     * @param name        the title
     * @param displayName what players read, at most 64 characters
     * @return a future with the changed title
     */
    public CompletableFuture<Title> setTitleDisplayName(String name, String displayName) {
        return titles.setDisplayName(name, displayName);
    }

    /**
     * @param name    the title
     * @param texture the base64 head texture; {@code null} or blank for the default one
     * @return a future with the changed title
     */
    public CompletableFuture<Title> setTitleTexture(String name, String texture) {
        return titles.setTexture(name, texture);
    }

    /**
     * Deletes a title nobody holds.
     *
     * @param name the title
     * @return a future with the deleted title. It fails when somebody holds it
     */
    public CompletableFuture<Title> deleteTitle(String name) {
        return titles.delete(name);
    }

    /**
     * @param name  the title
     * @param limit the most memberships to answer
     * @return a future with the memberships of the title that have not ended
     */
    public CompletableFuture<List<Membership>> titleHolders(String name, int limit) {
        return titles.holders(name, limit);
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
     * Gets the {@code agents} block of the settings as it is written.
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
     * Gets the API key the agent work of this plugin spends: {@code agents.token}, or the
     * one of MCAgents when it is {@code global}. Never log or show it.
     *
     * @return The key, blank when it is global and MCAgents has none.
     */
    public String getAgentsToken() {
        return agents.token();
    }
}
