package io.github.mcnaberius.bukkit.agents;

import io.github.mcnaberius.tools.MCAgentsToolAdapter;
import io.github.mcnaberius.tools.PluginTool;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Registers MCMembership's AI tools with MCAgents, when MCAgents is installed.
 * <p>
 * MCAgents is a {@code softdepend}, reached only by reflection: its provider
 * comes from the plugin's {@code getProvider()}, the {@code AITool} interface
 * is loaded from the plugin's own classloader, and each tool is handed over as
 * a proxy built by {@link MCAgentsToolAdapter}. Nothing here compiles against
 * MCAgents, so the same jar runs with or without it.
 * </p>
 * <p>
 * Failure degrades: an absent MCAgents logs one info line, and an installed one
 * that cannot be bound logs one warning. Neither stops this plugin enabling.
 * </p>
 */
public final class MCAgentsToolRegistrar {

    /**
     * The name MCAgents registers under.
     */
    public static final String PLUGIN_NAME = "MCAgents";

    /**
     * The plugin accessor returning the MCAgents provider.
     */
    static final String PROVIDER_METHOD = "getProvider";

    /**
     * The provider method taking one {@code AITool}.
     */
    static final String REGISTER_TOOL_METHOD = "registerTool";

    /**
     * The optional provider method adding a tool category.
     */
    static final String REGISTER_CATEGORY_METHOD = "registerCategory";

    /**
     * The category the membership tools are listed under, and its description.
     */
    static final String CATEGORY_ID = "membership";
    static final String CATEGORY_DESCRIPTION =
            "The calling player's own memberships, ranks and titles, and when they expire.";

    private MCAgentsToolRegistrar() {
    }

    /**
     * Registers the tools with the MCAgents plugin, if there is one.
     *
     * @param agents the MCAgents plugin, or {@code null} when it is not installed
     * @param tools  the tools to register
     * @param logger the logger for the single outcome line
     * @return the number of tools registered
     */
    public static int register(Plugin agents, List<? extends PluginTool> tools, Logger logger) {
        if (agents == null) {
            logger.info(PLUGIN_NAME + " is not installed. MCMembership AI tools are not registered.");
            return 0;
        }
        if (!agents.isEnabled()) {
            logger.warning(PLUGIN_NAME + " is installed but not enabled. MCMembership AI tools are not registered.");
            return 0;
        }
        try {
            Object provider = agents.getClass().getMethod(PROVIDER_METHOD).invoke(agents);
            int count = registerWith(provider, agents.getClass().getClassLoader(), tools);
            logger.info("Registered " + count + " MCMembership AI tools with " + PLUGIN_NAME + ".");
            return count;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            logger.log(Level.WARNING, "Could not register MCMembership AI tools with " + PLUGIN_NAME
                    + "; the tools are unavailable but the plugin carries on.", MCAgentsToolAdapter.rootCause(e));
            return 0;
        }
    }

    /**
     * Registers the tools on a resolved provider.
     *
     * @param provider the MCAgents provider
     * @param loader   the MCAgents plugin's classloader
     * @param tools    the tools to register
     * @return the number of tools registered
     * @throws ReflectiveOperationException when the provider does not expose the expected surface
     */
    static int registerWith(Object provider, ClassLoader loader, List<? extends PluginTool> tools)
            throws ReflectiveOperationException {
        if (provider == null) {
            throw new IllegalStateException(PLUGIN_NAME + " has no provider yet");
        }
        Class<?> aiTool = MCAgentsToolAdapter.aiToolInterface(loader);
        Method registerTool = provider.getClass().getMethod(REGISTER_TOOL_METHOD, aiTool);
        registerCategory(provider);

        int count = 0;
        for (PluginTool tool : tools) {
            registerTool.invoke(provider, MCAgentsToolAdapter.adapt(loader, tool));
            count++;
        }
        return count;
    }

    /**
     * Adds the membership category where the provider supports it. The category
     * only helps the AI find the tools, so a provider without the method is
     * not a failure.
     */
    private static void registerCategory(Object provider) throws ReflectiveOperationException {
        Method registerCategory;
        try {
            registerCategory = provider.getClass().getMethod(REGISTER_CATEGORY_METHOD, String.class, String.class);
        } catch (NoSuchMethodException absent) {
            return;
        }
        registerCategory.invoke(provider, CATEGORY_ID, CATEGORY_DESCRIPTION);
    }
}
