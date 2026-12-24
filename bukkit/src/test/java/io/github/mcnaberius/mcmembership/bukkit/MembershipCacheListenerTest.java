package io.github.mcnaberius.mcmembership.bukkit;

import io.github.mcnaberius.mcmembership.api.account.MembershipAccountSource;
import io.github.mcengine.mclibs.api.account.AccountTypes;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the player cache listener.
 * <p>
 * Memberships belong to the player, so the listener keys to the player account
 * type and warms and evicts on join and quit. It needs a live server to run its
 * bodies, so the wiring is what is asserted here.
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
        assertEquals(MembershipAccountSource.class,
                MCMembershipPlugin.class.getMethod("getAccountSource").getReturnType());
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
