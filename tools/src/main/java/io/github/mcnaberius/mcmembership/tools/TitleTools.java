package io.github.mcnaberius.mcmembership.tools;

import io.github.mcengine.mclibs.common.agent.ToolArguments;
import io.github.mcengine.mclibs.api.agent.AgentTool;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/** The tools for titles and for the memberships of any player. */
final class TitleTools {

    private static final String TITLE = "The title name, as list_titles shows it, such as zombie_slayer.";

    private static final String PLAYER = "The player name or UUID.";

    private TitleTools() {
    }

    static List<AgentTool> all(MembershipActions actions) {
        return List.of(
                tool("list_titles", "Lists every title that exists on this server. A title exists only when this "
                                + "lists it; settings never make one. Read-only.",
                        false, arguments -> actions.titles()),
                tool("create_title", "Makes a new title. Give it to a player with give_title afterwards.",
                        true, arguments -> actions.createTitle(text(arguments, "name"), text(arguments, "display_name"),
                                text(arguments, "texture")),
                        required("name", "The new unique name: 1 to 50 of a-z, 0-9 and _."),
                        optional("display_name", "What players read. The name when left out."),
                        optional("texture", "The base64 head texture. The default one when left out.")),
                tool("rename_title", "Renames a title. Its holders keep it.", true,
                        arguments -> actions.renameTitle(text(arguments, "name"), text(arguments, "new_name")),
                        required("name", TITLE), required("new_name", "1 to 50 of a-z, 0-9 and _.")),
                tool("set_title_display_name", "Changes what players read for a title.", true,
                        arguments -> actions.setDisplayName(text(arguments, "name"), text(arguments, "display_name")),
                        required("name", TITLE), required("display_name", "At most 64 characters.")),
                tool("set_title_texture", "Changes the head texture of a title.", true,
                        arguments -> actions.setTexture(text(arguments, "name"), text(arguments, "texture")),
                        required("name", TITLE),
                        optional("texture", "The base64 head texture. The default one when left out.")),
                tool("delete_title", "Deletes a title nobody holds. Revoke it from its holders first.", true,
                        arguments -> actions.deleteTitle(text(arguments, "name")), required("name", TITLE)),
                tool("list_title_holders", "Lists the players who hold a title. Read-only.", false,
                        arguments -> actions.holders(text(arguments, "name")), required("name", TITLE)),
                tool("get_player_memberships", "Lists the titles of any player and when each ends. Read-only.", false,
                        arguments -> actions.memberships(text(arguments, "player")), required("player", PLAYER)),
                new ActionTool("get_my_title_history", "Tells the calling player how many times and when they got each "
                                + "title, until when, and how it ended. Read-only.",
                        "{\"type\":\"object\",\"properties\":{},\"required\":[]}", List.of(MembershipTools.CATEGORY_ID), false,
                        (arguments, caller) -> actions.myHistory(caller)),
                tool("get_player_title_history", "Tells how many times and when a player got titles, from whom, until "
                                + "when, and how each ended. Read-only.", false,
                        arguments -> actions.history(text(arguments, "player"), text(arguments, "title")),
                        required("player", PLAYER), optional("title", "Only this title. Every title when left out.")),
                tool("get_title_history", "Tells which players got a title, how many times and when. Read-only.", false,
                        arguments -> actions.titleHistory(text(arguments, "name")), required("name", TITLE)),
                tool("give_title", "Gives a player an existing title, for a time or for ever. Giving one they hold "
                                + "sets the new end. It does not make titles: use create_title for that.",
                        List.of(MembershipTools.CATEGORY_ID, AgentTool.REWARD_CATEGORY), true,
                        arguments -> actions.give(text(arguments, "player"), text(arguments, "title"),
                                text(arguments, "duration")),
                        required("player", PLAYER), required("title", TITLE),
                        optional("duration", "Such as 30d, 12h or 1d12h. Never ends when left out.")),
                tool("give_new_title", "Gives a player a title, and makes the title first when it does not exist. Use it "
                                + "as the reward when list_titles is not available or does not show the title.",
                        List.of(MembershipTools.CATEGORY_ID, AgentTool.REWARD_CATEGORY), true,
                        arguments -> actions.giveNew(text(arguments, "player"), text(arguments, "title"),
                                text(arguments, "display_name"), text(arguments, "duration")),
                        required("player", PLAYER), required("title", "The title, such as zombie_slayer."),
                        optional("display_name", "What players read, such as Zombie Slayer. Only for a title it makes."),
                        optional("duration", "Such as 30d, 12h or 1d12h. Never ends when left out.")),
                tool("revoke_title", "Takes a title away from a player.", true,
                        arguments -> actions.revoke(text(arguments, "player"), text(arguments, "title")),
                        required("player", PLAYER), required("title", TITLE)));
    }

    private static AgentTool tool(String name, String description, boolean confirmed,
                                  Function<Map<String, Object>, CompletableFuture<String>> work, Argument... arguments) {
        return tool(name, description, List.of(MembershipTools.CATEGORY_ID), confirmed, work, arguments);
    }

    private static AgentTool tool(String name, String description, List<String> categories, boolean confirmed,
                                  Function<Map<String, Object>, CompletableFuture<String>> work, Argument... arguments) {
        List<String> properties = new ArrayList<>();
        List<String> required = new ArrayList<>();
        for (Argument argument : arguments) {
            properties.add("\"" + argument.name() + "\":{\"type\":\"string\",\"description\":\""
                    + argument.description() + "\"}");
            if (argument.needed()) {
                required.add("\"" + argument.name() + "\"");
            }
        }
        String schema = "{\"type\":\"object\",\"properties\":{" + String.join(",", properties)
                + "},\"required\":[" + String.join(",", required) + "]}";
        return new ActionTool(name, description, schema, categories, confirmed, (values, caller) -> work.apply(values));
    }

    private static String text(Map<String, Object> arguments, String name) {
        return ToolArguments.text(arguments, name);
    }

    private static Argument required(String name, String description) {
        return new Argument(name, description, true);
    }

    private static Argument optional(String name, String description) {
        return new Argument(name, description, false);
    }

    private record Argument(String name, String description, boolean needed) {
    }
}
