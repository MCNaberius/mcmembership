package io.github.mcnaberius.mcmembership.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;

import java.util.ArrayList;
import java.util.List;

/**
 * Every membership tool, and the MCAgents category they are listed under.
 */
public final class MembershipTools {

    /** The category id. */
    public static final String CATEGORY_ID = "membership";

    /** What the category's tools do, written for the AI model. */
    public static final String CATEGORY_DESCRIPTION =
            "Titles and memberships: the caller's own, and listing, creating, renaming, deleting, giving and "
                    + "revoking titles. A title exists only when list_titles shows it; it is never a setting.";

    private MembershipTools() {
    }

    /**
     * Creates the tools.
     *
     * @param port    the plugin-side data access
     * @param actions what the title tools do
     * @return the tools
     */
    public static List<AgentTool> all(MembershipToolPort port, MembershipActions actions) {
        List<AgentTool> tools = new ArrayList<>(List.of(new GetMyMembershipsTool(port), new CheckMyMembershipTool(port)));
        tools.addAll(TitleTools.all(actions));
        return List.copyOf(tools);
    }
}
