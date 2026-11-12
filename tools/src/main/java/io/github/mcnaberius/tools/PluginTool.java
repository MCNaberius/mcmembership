package io.github.mcnaberius.tools;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Local mirror of the MCAgents {@code io.github.mcpaimon.mcagents.tools.AITool}
 * contract.
 * <p>
 * The methods match {@code AITool} one for one, except that {@link #execute}
 * receives a platform-free {@link ToolCaller} instead of MCAgents'
 * {@code AIAccount}. {@link MCAgentsToolAdapter} bridges the two at runtime, so
 * this module never compiles against MCAgents.
 * </p>
 */
public interface PluginTool {

    /**
     * Gets the unique snake_case name the AI calls this tool by.
     *
     * @return the tool name
     */
    String getName();

    /**
     * Gets the description of what the tool does, written for the AI model.
     *
     * @return the tool description
     */
    String getDescription();

    /**
     * Gets the JSON schema describing the tool's arguments.
     *
     * @return a valid JSON schema string
     */
    String getParametersJsonSchema();

    /**
     * Gets the MCAgents category ids this tool belongs to.
     *
     * @return the category ids
     */
    List<String> getCategories();

    /**
     * The prefix of the node a tool gets when it does not name one itself.
     */
    String PERMISSION_PREFIX = "mcnaberius.mcmembership.tool.";

    /**
     * Gets the permission node a player needs before MCAgents offers this tool
     * to the AI or runs it for them; operators always pass and the server
     * caller is never restricted. MCAgents 6.9.0 and later read it through
     * {@link MCAgentsToolAdapter}; older versions ignore it.
     *
     * @return the node; {@value #PERMISSION_PREFIX} followed by the tool name
     *         unless the tool overrides it.
     */
    default String getPermission() {
        return PERMISSION_PREFIX + getName();
    }

    /**
     * Runs the tool.
     *
     * @param arguments the arguments parsed from the AI's function call, never {@code null}
     * @param caller    the account the request runs for
     * @return a future completing with the text sent back to the AI; it never
     *         completes exceptionally for an expected failure, which is reported
     *         as an {@code "Error: ..."} string instead
     */
    CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller);
}
