package io.github.mcnaberius.mcmembership.bukkit;

import io.github.mcnaberius.mcmembership.api.account.MembershipAccountSource;
import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.common.MCMembershipProvider;
import io.github.mcnaberius.mcmembership.common.MembershipCache;
import io.github.mcnaberius.mcmembership.common.MembershipHistory;
import io.github.mcnaberius.mcmembership.common.MembershipChanges;
import io.github.mcnaberius.mcmembership.common.Titles;
import io.github.mcengine.mclibs.api.account.AccountTypes;
import io.github.mcengine.mclibs.api.agent.AgentAccess;
import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcnaberius.mcmembership.common.MembershipListener;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the player cache listener.
 * <p>
 * Memberships belong to the player, so the listener keys to the player account
 * type and warms and evicts on join and quit.
 * </p>
 */
class MembershipCacheListenerTest {

    @Test
    @DisplayName("The player listener keys to the player account type")
    void testListenerKeysToThePlayer() {
        assertEquals(AccountTypes.PLAYER, MCMembershipPlayerListener.ACCOUNT_TYPE);
    }

    @Test
    @DisplayName("The player listener is a Bukkit listener handling join and quit")
    void testPlayerListenerHandlesJoinAndQuit() throws NoSuchMethodException {
        assertTrue(Listener.class.isAssignableFrom(MCMembershipPlayerListener.class),
                "the player binding is driven by Bukkit join and quit events");

        assertHandler(MCMembershipPlayerListener.class.getMethod("onPlayerJoin", PlayerJoinEvent.class));
        assertHandler(MCMembershipPlayerListener.class.getMethod("onPlayerQuit", PlayerQuitEvent.class));
    }

    @Test
    @DisplayName("The chosen binding is readable by third-party plugins")
    void testAccountSourceIsExposed() throws NoSuchMethodException {
        // A consumer keying its own memberships must be able to ask which
        // binding this server uses rather than hard-coding it.
        assertEquals(String.class, MCMembershipProvider.class.getMethod("accountType").getReturnType());
    }

    @Test
    @DisplayName("A join reads again, also when an older answer is still in memory")
    void testJoinReadsAgain() {
        AtomicInteger reads = new AtomicInteger();
        IMembershipDatabase database = fake(IMembershipDatabase.class, method -> {
            reads.incrementAndGet();
            return CompletableFuture.completedFuture(List.of());
        });
        MembershipCache cache = new MembershipCache(database);
        UUID player = UUID.randomUUID();
        cache.get(AccountTypes.PLAYER, player.toString()).join();

        new MCMembershipPlayerListener(new MCMembershipProvider(cache, new MembershipChanges(database, cache, new Titles(database, cache),
                MembershipListener.NONE),
                MembershipAccountSource.players(), new AgentAccess(new AgentsSettings("", Map.of()), Optional::empty),
                new Titles(database, cache), new MembershipHistory(database, new Titles(database, cache))))
                .onPlayerJoin(new PlayerJoinEvent(fake(Player.class, method -> player), ""));

        assertEquals(2, reads.get());
    }

    private static <T> T fake(Class<T> type, Function<Method, Object> answer) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, arguments) -> answer.apply(method)));
    }

    /**
     * Asserts a handler is annotated and observes only transitions that took
     * effect, at MONITOR priority.
     */
    private static void assertHandler(Method handler) {
        EventHandler annotation = handler.getAnnotation(EventHandler.class);
        assertNotNull(annotation, handler.getName() + " must be an @EventHandler");
        assertEquals(EventPriority.MONITOR, annotation.priority(),
                handler.getName() + " must observe the transition, not influence it");
    }
}
