package io.github.mcnaberius.bukkit.agents;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests the reflective read of MCAgents' own {@code agents.model} and
 * {@code agents.token}, against stand-ins for the plugin class of MCAgents
 * 6.2.0 and of an older release.
 */
class MCAgentsGlobalTest {

    /** Stands in for MCAgents 6.2.0's plugin class: the two public getters. */
    public static final class CurrentPlugin {
        public String getAgentsModel() {
            return "openrouter/free";
        }

        public String getAgentsToken() {
            return "sk-or-global";
        }
    }

    /** Stands in for an MCAgents older than 6.2.0: only the provider getters. */
    public static final class OlderPlugin {
        public OlderProvider getProvider() {
            return new OlderProvider();
        }
    }

    /** The provider of an older MCAgents. */
    public static final class OlderProvider {
        public String getDefaultModel() {
            return "openai/gpt-5";
        }

        public String getServerApiKey() {
            return "sk-or-old";
        }
    }

    /** A plugin object exposing neither surface. */
    public static final class UnrelatedPlugin {
    }

    @Test
    @DisplayName("MCAgents 6.2.0 answers through its plugin getters")
    void testReadsPluginGetters() {
        CurrentPlugin plugin = new CurrentPlugin();

        assertEquals("openrouter/free", MCAgentsGlobal.read(plugin, "getAgentsModel", "getDefaultModel"));
        assertEquals("sk-or-global", MCAgentsGlobal.read(plugin, "getAgentsToken", "getServerApiKey"));
    }

    @Test
    @DisplayName("An older MCAgents answers through its provider")
    void testFallsBackToProvider() {
        OlderPlugin plugin = new OlderPlugin();

        assertEquals("openai/gpt-5", MCAgentsGlobal.read(plugin, "getAgentsModel", "getDefaultModel"));
        assertEquals("sk-or-old", MCAgentsGlobal.read(plugin, "getAgentsToken", "getServerApiKey"));
    }

    @Test
    @DisplayName("A plugin with neither surface answers blank")
    void testUnrelatedPluginIsBlank() {
        assertEquals("", MCAgentsGlobal.read(new UnrelatedPlugin(), "getAgentsModel", "getDefaultModel"));
    }
}
