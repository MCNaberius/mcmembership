package io.github.mcnaberius.mcmembership.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Locks the permission node of every tool to what {@code plugin.yml} declares.
 */
class ToolPermissionTest {

    @Test
    void registeredToolsKeepTheirNodes() {
        MembershipToolPort port = new MembershipToolPort() {
            @Override
            public boolean isOnlinePlayer(UUID playerUuid) {
                return false;
            }

            @Override
            public CompletableFuture<Snapshot> memberships(UUID playerUuid) {
                throw new UnsupportedOperationException();
            }
        };

        List<AgentTool> tools = MembershipTools.all(port, null);

        tools.forEach(tool -> assertEquals("mcnaberius.mcmembership.tool." + tool.getName(), tool.getPermission()));
        assertEquals("get_my_memberships check_my_membership list_titles create_title rename_title "
                        + "set_title_display_name set_title_texture delete_title list_title_holders "
                        + "get_player_memberships get_my_title_history get_player_title_history get_title_history give_title give_new_title revoke_title",
                tools.stream().map(AgentTool::getName).collect(Collectors.joining(" ")));
        assertEquals("create_title rename_title set_title_display_name set_title_texture delete_title give_title give_new_title revoke_title",
                tools.stream().filter(AgentTool::needsConfirmation).map(AgentTool::getName).collect(Collectors.joining(" ")));
        assertEquals(List.of("give_title", "give_new_title"), tools.stream()
                .filter(tool -> tool.getCategories().contains(AgentTool.REWARD_CATEGORY)).map(AgentTool::getName).toList());
        assertTrue(tools.stream().allMatch(tool -> tool.getParametersJsonSchema().startsWith("{")));
    }
}
