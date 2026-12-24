package io.github.mcnaberius.mcmembership.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;

import java.util.List;

/**
 * Every membership tool, and the MCAgents category they are listed under.
 */
public final class MembershipTools {

    /** The category id. */
    public static final String CATEGORY_ID = "membership";

    /** What the category's tools do, written for the AI model. */
    public static final String CATEGORY_DESCRIPTION =
            "The calling player's own memberships, ranks and titles, and when they expire.";

    private MembershipTools() {
    }

    /**
     * Creates the tools.
     *
     * @param port the plugin-side data access
     * @return the tools
     */
    public static List<AgentTool> all(MembershipToolPort port) {
        return List.of(new GetMyMembershipsTool(port), new CheckMyMembershipTool(port));
    }
}
