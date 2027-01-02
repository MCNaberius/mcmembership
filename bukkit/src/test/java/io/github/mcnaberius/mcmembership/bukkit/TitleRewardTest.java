package io.github.mcnaberius.mcmembership.bukkit;

import io.github.mcengine.mclibs.api.agent.AgentAccess;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcnaberius.mcmembership.api.account.MembershipAccountSource;
import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.Title;
import io.github.mcnaberius.mcmembership.common.MCMembershipProvider;
import io.github.mcnaberius.mcmembership.common.MembershipCache;
import io.github.mcnaberius.mcmembership.common.MembershipHistory;
import io.github.mcnaberius.mcmembership.common.MembershipChanges;
import io.github.mcnaberius.mcmembership.common.MembershipListener;
import io.github.mcnaberius.mcmembership.common.Titles;
import io.github.mcnaberius.mcmembership.tools.MembershipToolPort;
import io.github.mcnaberius.mcmembership.tools.MembershipTools;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** A reward of an achievement or quest, run as the server with the arguments the AI stored. */
class TitleRewardTest {

    private static final UUID PLAYER = UUID.randomUUID();
    private static final Title SLAYER = new Title("z", "zombie_slayer", "Zombie Slayer", null, Instant.EPOCH);

    @Test
    void theRewardGivesATitleWrittenAsPlayersReadIt() {
        IMembershipDatabase database = mock(IMembershipDatabase.class);
        when(database.getTitles()).thenReturn(CompletableFuture.completedFuture(List.of(SLAYER)));
        when(database.addOrUpdateMembership(eq("player"), eq(PLAYER.toString()), eq(SLAYER), any(Instant.class), any()))
                .thenAnswer(call -> CompletableFuture.completedFuture(new Membership("player", PLAYER.toString(),
                        SLAYER.id(), SLAYER.name(), call.getArgument(3), Instant.now())));
        MembershipAccountSource accounts = mock(MembershipAccountSource.class);
        when(accounts.accountType()).thenReturn("player");
        when(accounts.accountUuid(PLAYER)).thenReturn(CompletableFuture.completedFuture(Optional.of(PLAYER)));
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(PLAYER);
        Server server = mock(Server.class);
        when(server.getPlayerExact("Steve")).thenReturn(player);
        MembershipCache cache = new MembershipCache(database);
        Titles titles = new Titles(database, cache);
        MCMembershipProvider provider = new MCMembershipProvider(cache, new MembershipChanges(database, cache, titles, MembershipListener.NONE),
                accounts, new AgentAccess(new AgentsSettings("", Map.of()), Optional::empty), titles, new MembershipHistory(database, titles));
        AgentTool tool = MembershipTools.all(mock(MembershipToolPort.class), new BukkitMembershipActions(server, provider))
                .stream().filter(found -> found.getName().equals("give_title")).findFirst().orElseThrow();

        String answer = tool.execute(Map.of("player", "Steve", "title", "Zombie Slayer", "duration", "1d"),
                ToolCaller.SERVER).join();

        assertTrue(answer.startsWith("Steve now holds zombie_slayer: until "), answer);
    }
}
