package io.github.mcpaimon.mcagents.tools;

import io.github.mcpaimon.mcagents.api.model.AIAccount;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Test fixture: the MCAgents {@code AITool} contract at its real name, so the
 * reflective adapter is exercised against the same shape it binds at runtime.
 */
public interface AITool {

    String getName();

    String getDescription();

    String getParametersJsonSchema();

    List<String> getCategories();

    default String getPermission() {
        return "mcpaimon.mcagents.tool." + getName();
    }

    CompletableFuture<String> execute(Map<String, Object> arguments, AIAccount account);
}
