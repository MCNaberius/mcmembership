package io.github.mcnaberius.tools;

import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Proves every tool names a permission node and that MCAgents can read it
 * through the adapter's proxy.
 */
class ToolPermissionTest {

    private static PluginTool sampleTool() {
        return (PluginTool) Proxy.newProxyInstance(PluginTool.class.getClassLoader(), new Class<?>[] {PluginTool.class},
                (InvocationHandler) (proxy, method, args) -> {
                    if (method.isDefault()) {
                        return InvocationHandler.invokeDefault(proxy, method, args);
                    }
                    return "getName".equals(method.getName()) ? "sample_tool" : null;
                });
    }

    @Test
    void aToolWithoutItsOwnNodeGetsThePluginPrefix() {
        assertEquals(PluginTool.PERMISSION_PREFIX + "sample_tool", sampleTool().getPermission());
    }

    @Test
    void theAdapterAnswersGetPermission() throws Exception {
        io.github.mcpaimon.mcagents.tools.AITool aiTool = (io.github.mcpaimon.mcagents.tools.AITool)
                MCAgentsToolAdapter.adapt(getClass().getClassLoader(), sampleTool());

        assertEquals(PluginTool.PERMISSION_PREFIX + "sample_tool", aiTool.getPermission());
    }
}
