package io.github.mcnaberius.mcmembership.bukkit.commands;

import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcnaberius.mcmembership.tools.MembershipActions;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * The subcommands of {@code /membership} that list and change titles. Help and tab completion come
 * from the same table as the dispatch, so a sender only hears of what they may use.
 */
public final class TitleCommands {

    /**
     * @param path  the words after {@code /membership}
     * @param usage the arguments, {@code <needed>} and {@code [optional]}; {@code <title>} and
     *              {@code <player>} are completed
     */
    private record Subcommand(String path, String usage, String help, String permission,
                              BiFunction<CommandSender, String[], CompletableFuture<String>> run) {

        List<String> words() {
            return List.of(path.split(" "));
        }
    }

    private final List<Subcommand> subcommands;

    private final Supplier<List<String>> titleNames;

    private final Logger logger;

    /**
     * @param actions    what the subcommands do
     * @param titleNames the title names for tab completion
     * @param logger     where a failure is reported
     */
    public TitleCommands(MembershipActions actions, Supplier<List<String>> titleNames, Logger logger) {
        this.titleNames = titleNames;
        this.logger = logger;
        this.subcommands = List.of(
                new Subcommand("titles", "", "List all titles", MembershipPermissions.TITLES,
                        (sender, args) -> actions.titles()),
                new Subcommand("title create", "<name> [display name]", "Make a title",
                        MembershipPermissions.TITLE_CREATE,
                        (sender, args) -> actions.createTitle(args[0], rest(args, 1), "")),
                new Subcommand("title rename", "<title> <new name>", "Rename a title",
                        MembershipPermissions.TITLE_RENAME, (sender, args) -> actions.renameTitle(args[0], args[1])),
                new Subcommand("title display", "<title> <display name>", "Change what players read",
                        MembershipPermissions.TITLE_DISPLAY,
                        (sender, args) -> actions.setDisplayName(args[0], rest(args, 1))),
                new Subcommand("title texture", "<title> <base64|default>", "Change the head texture",
                        MembershipPermissions.TITLE_TEXTURE, (sender, args) -> actions.setTexture(args[0], args[1])),
                new Subcommand("title delete", "<title>", "Delete a title nobody holds",
                        MembershipPermissions.TITLE_DELETE, (sender, args) -> actions.deleteTitle(args[0])),
                new Subcommand("title holders", "<title>", "List who holds a title",
                        MembershipPermissions.TITLE_HOLDERS, (sender, args) -> actions.holders(args[0])),
                new Subcommand("list", "<player>", "List the titles of a player", MembershipPermissions.LIST,
                        (sender, args) -> actions.memberships(args[0])),
                new Subcommand("history", "", "Show how often and when you got each title", MembershipPermissions.HISTORY,
                        (sender, args) -> actions.myHistory(caller(sender))),
                new Subcommand("received", "<player> [title]", "Show how often and when a player got titles",
                        MembershipPermissions.RECEIVED,
                        (sender, args) -> actions.history(args[0], rest(args, 1))),
                new Subcommand("title history", "<title>", "Show who got a title, how often and when",
                        MembershipPermissions.TITLE_HISTORY, (sender, args) -> actions.titleHistory(args[0])),
                new Subcommand("grant", "<player> <title> [duration]", "Give a title, such as for 30d",
                        MembershipPermissions.GRANT,
                        (sender, args) -> actions.give(args[0], args[1], args.length > 2 ? args[2] : "")),
                new Subcommand("revoke", "<player> <title>", "Take a title away", MembershipPermissions.REVOKE,
                        (sender, args) -> actions.revoke(args[0], args[1])));
    }

    /**
     * Runs the subcommand the words name.
     *
     * @return false when they name none
     */
    boolean run(CommandSender sender, String[] args) {
        Subcommand found = subcommands.stream().filter(sub -> startsWith(args, sub.words())).findFirst().orElse(null);
        if (found == null) {
            return false;
        }
        if (!sender.hasPermission(found.permission())) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to do that.");
            return true;
        }
        String[] rest = Arrays.copyOfRange(args, found.words().size(), args.length);
        if (rest.length < found.usage().chars().filter(c -> c == '<').count()) {
            sender.sendMessage(ChatColor.RED + "Usage: /membership " + found.path() + " " + found.usage());
            return true;
        }
        found.run().apply(sender, rest)
                .thenAccept(answer -> sender.sendMessage(ChatColor.YELLOW + answer))
                .exceptionally(failure -> {
                    refused(sender, failure);
                    return null;
                });
        return true;
    }

    private static ToolCaller caller(CommandSender sender) {
        return sender instanceof Player player ? ToolCaller.player(player.getUniqueId()) : ToolCaller.SERVER;
    }

    /** One line for each subcommand the sender may use. */
    List<String> help(CommandSender sender) {
        return allowed(sender)
                .map(sub -> "/membership " + sub.path() + (sub.usage().isEmpty() ? "" : " " + sub.usage())
                        + " - " + sub.help())
                .toList();
    }

    /** The words that may come last in {@code args}. */
    Stream<String> suggest(CommandSender sender, String[] args) {
        int last = args.length - 1;
        return allowed(sender).flatMap(sub -> {
            List<String> words = sub.words();
            if (last < words.size()) {
                return startsWith(args, words.subList(0, last)) ? Stream.of(words.get(last)) : Stream.empty();
            }
            if (!startsWith(args, words)) {
                return Stream.empty();
            }
            String[] usage = sub.usage().split(" (?=[<\\[])");
            int argument = last - words.size();
            return argument < usage.length ? values(usage[argument]) : Stream.empty();
        }).distinct();
    }

    private Stream<String> values(String argument) {
        return switch (argument) {
            case "<title>", "[title]" -> titleNames.get().stream();
            case "<player>" -> Bukkit.getOnlinePlayers().stream().map(Player::getName);
            default -> Stream.empty();
        };
    }

    private Stream<Subcommand> allowed(CommandSender sender) {
        return subcommands.stream().filter(sub -> sender.hasPermission(sub.permission()));
    }

    private static boolean startsWith(String[] args, List<String> words) {
        if (args.length < words.size()) {
            return false;
        }
        for (int i = 0; i < words.size(); i++) {
            if (!args[i].toLowerCase(Locale.ROOT).equals(words.get(i))) {
                return false;
            }
        }
        return true;
    }

    private static String rest(String[] args, int from) {
        return String.join(" ", Arrays.copyOfRange(args, Math.min(from, args.length), args.length));
    }

    private void refused(CommandSender sender, Throwable failure) {
        Throwable cause = failure instanceof CompletionException ? Objects.requireNonNullElse(failure.getCause(), failure)
                : failure;
        if (cause instanceof IllegalArgumentException) {
            sender.sendMessage(ChatColor.RED + cause.getMessage());
            return;
        }
        logger.log(Level.SEVERE, "A /membership subcommand failed", cause);
        sender.sendMessage(ChatColor.RED + "It did not work. Try again later.");
    }
}
