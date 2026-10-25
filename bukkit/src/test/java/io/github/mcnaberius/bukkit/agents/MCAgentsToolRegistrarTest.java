package io.github.mcnaberius.bukkit.agents;

import io.github.mcnaberius.tools.CheckMyMembershipTool;
import io.github.mcnaberius.tools.GetMyMembershipsTool;
import io.github.mcnaberius.tools.MembershipToolPort;
import io.github.mcnaberius.tools.PluginTool;
import io.github.mcpaimon.mcagents.tools.AITool;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the reflective registration of the membership tools with MCAgents.
 * <p>
 * The provider here stands in for {@code MCAgentsProvider}, binding the same
 * method names against fixtures at MCAgents' real class names, so a renamed
 * method or interface in this registrar fails the build instead of a server.
 * </p>
 */
class MCAgentsToolRegistrarTest {

    /** Stands in for MCAgentsProvider: the two methods the registrar binds. */
    public static final class FakeProvider {
        final List<AITool> tools = new ArrayList<>();
        final Map<String, String> categories = new LinkedHashMap<>();

        public void registerTool(AITool tool) {
            tools.add(tool);
        }

        public boolean registerCategory(String id, String description) {
            return categories.putIfAbsent(id, description) == null;
        }
    }

    /** A provider from an MCAgents release without the expected method. */
    public static final class IncompatibleProvider {
    }

    private static final MembershipToolPort PORT = new MembershipToolPort() {
        @Override
        public boolean isOnlinePlayer(UUID playerUuid) {
            return false;
        }

        @Override
        public CompletableFuture<Snapshot> memberships(UUID playerUuid) {
            return CompletableFuture.completedFuture(Snapshot.notReady("player"));
        }
    };

    private static List<PluginTool> tools() {
        return List.of(new GetMyMembershipsTool(PORT), new CheckMyMembershipTool(PORT));
    }

    @Test
    @DisplayName("Every tool is registered as an AITool, with its category")
    void testRegistersEveryTool() throws Exception {
        FakeProvider provider = new FakeProvider();

        int count = MCAgentsToolRegistrar.registerWith(provider, getClass().getClassLoader(), tools());

        assertEquals(2, count);
        assertEquals(List.of("get_my_memberships", "check_my_membership"),
                provider.tools.stream().map(AITool::getName).toList());
        assertTrue(provider.categories.containsKey(MCAgentsToolRegistrar.CATEGORY_ID));
    }

    @Test
    @DisplayName("An incompatible provider is a reflective failure, not a crash")
    void testIncompatibleProviderFails() {
        assertThrows(NoSuchMethodException.class, () -> MCAgentsToolRegistrar.registerWith(
                new IncompatibleProvider(), getClass().getClassLoader(), tools()));
    }

    @Test
    @DisplayName("Without MCAgents the registrar logs one info line and registers nothing")
    void testAbsentMcAgents() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        List<LogRecord> records = new ArrayList<>();
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                records.add(record);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });

        assertEquals(0, MCAgentsToolRegistrar.register(null, tools(), logger));
        assertEquals(1, records.size());
        assertEquals(java.util.logging.Level.INFO, records.getFirst().getLevel());
    }
}
