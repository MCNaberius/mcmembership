package io.github.mcnaberius.mcmembership.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.BiFunction;

/** A tool that runs one of the {@link MembershipActions}. MCAgents checks its permission node. */
record ActionTool(String name, String description, String schema, List<String> categories, boolean confirmed,
                  BiFunction<Map<String, Object>, ToolCaller, CompletableFuture<String>> work) implements AgentTool {

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public String getParametersJsonSchema() {
        return schema;
    }

    @Override
    public List<String> getCategories() {
        return categories;
    }

    @Override
    public String getPermission() {
        return "mcnaberius.mcmembership.tool." + name;
    }

    @Override
    public boolean needsConfirmation() {
        return confirmed;
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        try {
            return work.apply(arguments, caller).exceptionally(ActionTool::failure);
        } catch (RuntimeException e) {
            return CompletableFuture.completedFuture(failure(e));
        }
    }

    private static String failure(Throwable error) {
        Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
        return "Error: " + (cause instanceof IllegalArgumentException ? cause.getMessage()
                : "It did not work. Try again later.");
    }
}
