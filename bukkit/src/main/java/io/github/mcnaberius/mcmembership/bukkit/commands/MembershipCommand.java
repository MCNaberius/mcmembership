package io.github.mcnaberius.mcmembership.bukkit.commands;

import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.Title;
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
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * {@code /membership} — opens the paged membership GUI for the sender's own
 * membership account. Requires {@link MembershipPermissions#USE}, which
 * defaults to {@code true} so every player has it until an operator revokes it.
 * <p>
 * That account is the player's own. The command asks the {@link MCMembershipProvider} rather than deciding, then
 * loads that account's active memberships asynchronously before opening the GUI
 * on the player's thread. Every membership type renders as a custom head,
 * named and textured by its title. A title without a texture gets the {@code default_texture}
 * setting.
 * <p>
 * The subcommands are those of {@link TitleCommands}. Tab completion never falls back to Bukkit's
 * default list of online player names.
 */
public class MembershipCommand implements CommandExecutor, TabCompleter {

    private final MCMembershipProvider provider;

    /** The head of a title that has none. */
    private final String defaultTexture;

    private final TitleCommands titles;

    private final MembershipGui gui;

    /**
     * Logger used to report failures while assembling the GUI data.
     */
    private final Logger logger;

    /**
     * Constructs the command.
     * @param provider The membership provider.
     * @param defaultTexture The head of a title that has none.
     * @param titles The title subcommands.
     * @param gui Shows the memberships.
     * @param logger The plugin logger for error reporting.
     */
    public MembershipCommand(MCMembershipProvider provider, String defaultTexture, TitleCommands titles,
                             MembershipGui gui, Logger logger) {
        this.provider = provider;
        this.defaultTexture = defaultTexture;
        this.titles = titles;
        this.gui = gui;
        this.logger = logger;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length >= 1 && args[0].equalsIgnoreCase("help")) {
            help(sender);
            return true;
        }
        if (titles.run(sender, args)) {
            return true;
        }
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
        String account = provider.accountType();

        if (!provider.accountsReady()) {
            player.sendMessage(ChatColor.RED + "The " + account
                    + " system is not ready yet. Try again in a moment.");
            return true;
        }

        provider.accountUuid(player.getUniqueId())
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
        if (args.length == 0) {
            return List.of();
        }
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        Stream<String> words = titles.suggest(sender, args);
        return (args.length == 1 ? Stream.concat(words, Stream.of("help")) : words)
                .filter(word -> word.toLowerCase(Locale.ROOT).startsWith(typed))
                .toList();
    }

    /** Lists only what the reader may use. */
    private void help(CommandSender sender) {
        sender.sendMessage(ChatColor.YELLOW + "--- MCMembership ---");
        if (sender.hasPermission(MembershipPermissions.USE)) {
            sender.sendMessage(ChatColor.WHITE + "/membership - Show your memberships");
        }
        if (sender.hasPermission(MembershipPermissions.VERSION)) {
            sender.sendMessage(ChatColor.WHITE + "/membership version check - Check for a newer version");
        }
        titles.help(sender).forEach(line -> sender.sendMessage(ChatColor.WHITE + line));
    }

    /**
     * Loads the account's active memberships and opens the GUI.
     */
    private void openFor(Player player, UUID accountUuid) {
        provider.getAccountMemberships(provider.accountType(), accountUuid.toString())
                .thenAcceptBoth(provider.listTitles(), (memberships, all) -> {
                    Map<String, Title> byId = all.stream().collect(Collectors.toMap(Title::id, Function.identity()));
                    List<MembershipEntry> entries = new ArrayList<>(memberships.size());
                    for (Membership membership : memberships) {
                        Title title = byId.get(membership.titleId());
                        // Deleted since the memberships were read.
                        if (title != null) {
                            entries.add(new MembershipEntry(title.displayName(), membership.endedTime(),
                                    title.texture() != null ? title.texture() : defaultTexture));
                        }
                    }
                    gui.open(player, entries, 0);
                })
                .exceptionally(throwable -> {
                    this.logger.log(Level.SEVERE, "Failed to load memberships for "
                            + provider.accountType() + " " + accountUuid, throwable);
                    player.sendMessage(ChatColor.RED + "Could not load your memberships. Try again later.");
                    return null;
                });
    }
}
