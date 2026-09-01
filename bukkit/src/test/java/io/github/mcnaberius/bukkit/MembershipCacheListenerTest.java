package io.github.mcnaberius.bukkit;

import io.github.mcnaberius.api.account.MembershipAccountSource;
import io.github.mcnaberius.api.model.AccountTypes;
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
 * Tests the two cache listeners against each other.
 * <p>
 * Exactly one of them is registered per server — the identity listener where
 * MCIdentity is installed, the player listener where it is not — so what matters
 * is that they key to different account types and warm and evict on the
 * transitions their own binding actually has. Both need a live server to run
 * their bodies, so the wiring is what is asserted here.
 * </p>
 */
class MembershipCacheListenerTest {

    @Test
    @DisplayName("The two bindings key to different account types")
    void testBindingsKeyToDifferentAccountTypes() {
        assertEquals(AccountTypes.IDENTITY, MCMembershipIdentityListener.ACCOUNT_TYPE);
        assertEquals(AccountTypes.PLAYER, MCMembershipPlayerListener.ACCOUNT_TYPE);
        assertNotEquals(MCMembershipIdentityListener.ACCOUNT_TYPE,
                MCMembershipPlayerListener.ACCOUNT_TYPE,
                "a server must never hold the same account under both bindings");
    }

    @Test
    @DisplayName("The player listener is a Bukkit listener handling join and quit")
    void testPlayerListenerHandlesJoinAndQuit() throws NoSuchMethodException {
        assertTrue(Listener.class.isAssignableFrom(MCMembershipPlayerListener.class),
                "the player binding is driven by Bukkit events, unlike the reflective identity binding");

        assertHandler(MCMembershipPlayerListener.class.getMethod("onPlayerJoin", PlayerJoinEvent.class));
        assertHandler(MCMembershipPlayerListener.class.getMethod("onPlayerQuit", PlayerQuitEvent.class));
    }

    @Test
    @DisplayName("The identity listener stays free of Bukkit events")
    void testIdentityListenerIsNotABukkitListener() {
        // Its events are MCIdentity's, subscribed reflectively by the bridge, so
        // this class must not name them — that is what keeps MCIdentity off the
        // compile classpath.
        assertFalse(Listener.class.isAssignableFrom(MCMembershipIdentityListener.class));
    }

    @Test
    @DisplayName("The chosen binding is readable by third-party plugins")
    void testAccountSourceIsExposed() throws NoSuchMethodException {
        // A consumer keying its own memberships must be able to ask which
        // binding this server uses rather than hard-coding one of the two.
        assertEquals(MembershipAccountSource.class,
                AbstractMCMembershipPlugin.class.getMethod("getAccountSource").getReturnType());
    }

    /**
     * Asserts a handler is annotated and observes only transitions that took
     * effect, matching the MONITOR priority the identity bridge subscribes at.
     */
    private static void assertHandler(Method handler) {
        EventHandler annotation = handler.getAnnotation(EventHandler.class);
        assertNotNull(annotation, handler.getName() + " must be an @EventHandler");
        assertEquals(EventPriority.MONITOR, annotation.priority(),
                handler.getName() + " must observe the transition, not influence it");
    }
}
