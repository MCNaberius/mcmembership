package io.github.mcnaberius.mcmembership.bukkit.commands;

import io.github.mcnaberius.mcmembership.api.account.MembershipAccountSource;
import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.bukkit.config.MembershipTypeTextures;
import io.github.mcnaberius.mcmembership.bukkit.gui.MembershipEntry;
import io.github.mcnaberius.mcmembership.bukkit.gui.MembershipGui;
import io.github.mcnaberius.mcmembership.common.MCMembershipProvider;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * {@code /membership} — opens the paged membership GUI for the sender's own
 * membership account. Requires {@link MembershipPermissions#USE}, which
 * defaults to {@code true} so every player has it until an operator revokes it.
 * <p>
 * That account is the player's own. The command asks the {@link MembershipAccountSource} rather than deciding, then
 * loads that account's active memberships asynchronously before opening the GUI
 * on the player's thread. Every membership type renders as a custom head,
 * textured through the {@code types} config section (with the {@code default}
 * texture as fallback).
 * <p>
 * The command takes no arguments, so tab completion offers nothing rather than
 * Bukkit's default list of online player names.
 */
public class MembershipCommand implements CommandExecutor, TabCompleter {

    private final MCMembershipProvider provider;

    /**
     * The account lookup, bound to whatever this server keys memberships to.
     */
    private final MembershipAccountSource accounts;

    /**
     * Per-membership-type head textures from {@code config.yml}.
     */
    private final MembershipTypeTextures textures;

    private final MembershipGui gui;

    /**
     * Logger used to report failures while assembling the GUI data.
     */
    private final Logger logger;

    /**
     * Constructs the command.
     * @param provider The membership provider.
     * @param accounts The account lookup for this server's binding.
     * @param textures The per-type head textures.
     * @param gui Shows the memberships.
     * @param logger The plugin logger for error reporting.
     */
    public MembershipCommand(MCMembershipProvider provider, MembershipAccountSource accounts,
                             MembershipTypeTextures textures, MembershipGui gui, Logger logger) {
        this.provider = provider;
        this.accounts = accounts;
        this.textures = textures;
        this.gui = gui;
        this.logger = logger;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can open the membership GUI.");
            return true;
        }
        if (!player.hasPermission(MembershipPermissions.USE)) {
            player.sendMessage(ChatColor.RED + "You do not have permission to open the membership GUI.");
            return true;
        }
        // The account type names the binding in every message below, so the
        // wording follows the server's configuration instead of assuming one.
        // Nothing here branches on which binding is active.
        String account = accounts.accountType();

        if (!accounts.isReady()) {
            player.sendMessage(ChatColor.RED + "The " + account
                    + " system is not ready yet. Try again in a moment.");
            return true;
        }

        accounts.accountUuid(player.getUniqueId())
                .thenAccept(optAccount -> optAccount.ifPresentOrElse(
                        accountUuid -> openFor(player, accountUuid),
                        () -> player.sendMessage(ChatColor.RED + "You have no active " + account
                                + ". Memberships belong to it, so activate one first.")))
                .exceptionally(throwable -> {
                    this.logger.log(Level.SEVERE,
                            "Failed to resolve the " + account + " account for /membership", throwable);
                    player.sendMessage(ChatColor.RED + "Could not load your memberships. Try again later.");
                    return null;
                });
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }

    /**
     * Loads the account's active memberships and opens the GUI.
     */
    private void openFor(Player player, UUID accountUuid) {
        provider.getAccountMemberships(accounts.accountType(), accountUuid.toString())
                .thenAccept(memberships -> {
                    List<MembershipEntry> entries = new ArrayList<>(memberships.size());
                    for (Membership membership : memberships) {
                        entries.add(new MembershipEntry(
                                membership.type(),
                                membership.endedTime(),
                                textures.textureFor(membership.type())));
                    }
                    gui.open(player, entries, 0);
                })
                .exceptionally(throwable -> {
                    this.logger.log(Level.SEVERE, "Failed to load memberships for "
                            + accounts.accountType() + " " + accountUuid, throwable);
                    player.sendMessage(ChatColor.RED + "Could not load your memberships. Try again later.");
                    return null;
                });
    }
}
