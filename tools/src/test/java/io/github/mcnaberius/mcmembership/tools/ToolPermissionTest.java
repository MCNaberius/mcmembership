package io.github.mcnaberius.mcmembership.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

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

        assertEquals(Map.of(
                        "get_my_memberships", "mcnaberius.mcmembership.tool.get_my_memberships",
                        "check_my_membership", "mcnaberius.mcmembership.tool.check_my_membership"),
                MembershipTools.all(port).stream()
                        .collect(Collectors.toMap(AgentTool::getName, AgentTool::getPermission)));
    }
}
