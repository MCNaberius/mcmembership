package io.github.mcnaberius.mcmembership.bukkit;

import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.Title;
import io.github.mcnaberius.mcmembership.common.MCMembershipProvider;
import io.github.mcnaberius.mcmembership.common.MembershipTerm;
import io.github.mcnaberius.mcmembership.tools.EndTime;
import io.github.mcnaberius.mcmembership.tools.MembershipActions;

import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/** The title actions of the command and the AI tools, over {@link MCMembershipProvider}. */
public final class BukkitMembershipActions implements MembershipActions {

    /** The most holders one answer names. */
    private static final int MAX_HOLDERS = 50;

    private final Server server;

    private final MCMembershipProvider provider;

    /**
     * @param server   finds players by name
     * @param provider the membership provider
     */
    public BukkitMembershipActions(Server server, MCMembershipProvider provider) {
        this.server = server;
        this.provider = provider;
    }

    @Override
    public CompletableFuture<String> titles() {
        return provider.listTitles().thenApply(titles -> titles.isEmpty()
                ? "There are no titles yet."
                : "Titles (" + titles.size() + "):" + titles.stream()
                        .map(title -> "\n- " + title.name() + ": " + title.displayName())
                        .collect(Collectors.joining()));
    }

    @Override
    public CompletableFuture<String> createTitle(String name, String displayName, String texture) {
        return provider.createTitle(name, displayName, texture)
                .thenApply(title -> "Made the title " + described(title) + ".");
    }

    @Override
    public CompletableFuture<String> renameTitle(String name, String newName) {
        return provider.renameTitle(name, newName)
                .thenApply(title -> "Renamed " + name + " to " + title.name() + ".");
    }

    @Override
    public CompletableFuture<String> setDisplayName(String name, String displayName) {
        return provider.setTitleDisplayName(name, displayName)
                .thenApply(title -> "Changed the title " + described(title) + ".");
    }

    @Override
    public CompletableFuture<String> setTexture(String name, String texture) {
        return provider.setTitleTexture(name, texture)
                .thenApply(title -> "Changed the texture of " + title.name() + ".");
    }

    @Override
    public CompletableFuture<String> deleteTitle(String name) {
        return provider.deleteTitle(name).thenApply(title -> "Deleted the title " + title.name() + ".");
    }

    @Override
    public CompletableFuture<String> holders(String name) {
        return provider.titleHolders(name, MAX_HOLDERS + 1).thenApplyAsync(holders -> {
            if (holders.isEmpty()) {
                return "Nobody holds " + name + ".";
            }
            String list = holders.stream().limit(MAX_HOLDERS)
                    .map(holder -> "\n- " + holderName(holder) + ": " + end(holder.endedTime()))
                    .collect(Collectors.joining());
            return "Holders of " + name + ":" + list
                    + (holders.size() > MAX_HOLDERS ? "\nAnd more." : "");
        });
    }

    @Override
    public CompletableFuture<String> memberships(String player) {
        return account(player).thenCompose(account -> provider
                .getAccountMemberships(provider.accountType(), account.toString())
                .thenApply(memberships -> memberships.isEmpty()
                        ? player + " holds no title."
                        : "Titles of " + player + ":" + memberships.stream()
                                .map(membership -> "\n- " + membership.type() + ": " + end(membership.endedTime()))
                                .collect(Collectors.joining())));
    }

    @Override
    public CompletableFuture<String> give(String player, String title, String duration) {
        return CompletableFuture.completedFuture(null)
                .thenApply(ignored -> MembershipTerm.end(duration, Instant.now()))
                .thenCompose(end -> account(player).thenCompose(account -> provider
                        .grantMembership(provider.accountType(), account.toString(), title, end)))
                .thenApply(given -> player + " now holds " + given.type() + ": " + end(given.endedTime()) + ".");
    }

    @Override
    public CompletableFuture<String> giveNew(String player, String title, String displayName, String duration) {
        // The player and the duration first: a refused call must not leave a new title behind.
        return CompletableFuture.completedFuture(null)
                .thenApply(ignored -> MembershipTerm.end(duration, Instant.now()))
                .thenCompose(end -> account(player))
                .thenCompose(account -> provider.findOrCreateTitle(title, displayName))
                .thenCompose(made -> give(player, made.name(), duration));
    }

    @Override
    public CompletableFuture<String> revoke(String player, String title) {
        return account(player)
                .thenCompose(account -> provider.revokeMembership(provider.accountType(), account.toString(), title))
                .thenApply(revoked -> revoked ? "Took " + title + " from " + player + "."
                        : player + " does not hold " + title + ".");
    }

    /** The account of a player who has been on this server, by name or UUID. */
    private CompletableFuture<UUID> account(String player) {
        Player online = server.getPlayerExact(player);
        CompletableFuture<UUID> uuid = online != null
                ? CompletableFuture.completedFuture(online.getUniqueId())
                // A name the server does not know may be looked up over the network.
                : CompletableFuture.supplyAsync(() -> offline(player));
        return uuid.thenCompose(provider::accountUuid).thenApply(account -> account.orElseThrow(() ->
                new IllegalArgumentException(player + " has no " + provider.accountType() + " account.")));
    }

    private UUID offline(String player) {
        try {
            return UUID.fromString(player);
        } catch (IllegalArgumentException notAUuid) {
            OfflinePlayer known = server.getOfflinePlayer(player);
            if (!known.hasPlayedBefore()) {
                throw new IllegalArgumentException("No player named '" + player + "' has played here.");
            }
            return known.getUniqueId();
        }
    }

    private String holderName(Membership holder) {
        String name = provider.accountType().equals(holder.accountType())
                ? server.getOfflinePlayer(UUID.fromString(holder.accountUuid())).getName() : null;
        return name != null ? name : holder.accountType() + " " + holder.accountUuid();
    }

    private static String described(Title title) {
        return title.name() + " (" + title.displayName() + ")";
    }

    private static String end(Instant ended) {
        return EndTime.describe(ended, Instant.now());
    }
}
