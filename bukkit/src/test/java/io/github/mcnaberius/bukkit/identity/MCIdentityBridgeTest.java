package io.github.mcnaberius.bukkit.identity;

import io.github.mcnaberius.api.identity.IdentitySource;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the failure paths of the reflective MCIdentity binding.
 * <p>
 * MCIdentity is deliberately absent from the compile and test classpath — that
 * is the point of the bridge — so these tests cover what happens when the core
 * plugin cannot be resolved. The success path needs a live server and is
 * exercised on the test server instead.
 * </p>
 */
class MCIdentityBridgeTest {

    /**
     * A {@link Plugin} stand-in that answers only {@code getLogger()}. Its
     * classloader carries no MCIdentity classes, which is exactly the "core
     * plugin missing or incompatible" case.
     */
    private static Plugin stubPlugin() {
        Logger logger = Logger.getLogger(MCIdentityBridgeTest.class.getName());
        return (Plugin) Proxy.newProxyInstance(
                MCIdentityBridgeTest.class.getClassLoader(),
                new Class<?>[]{Plugin.class},
                (proxy, method, args) -> "getLogger".equals(method.getName()) ? logger : null);
    }

    @Test
    @DisplayName("Resolving without the core plugin yields an empty bridge, not a failure")
    void testResolveWithoutCorePlugin() {
        // MCIdentity is optional, so this is the ordinary case on a server that
        // does not run it. The caller reads the empty result as "bind to player
        // accounts instead"; nothing here may throw or refuse.
        assertEquals(Optional.empty(), MCIdentityBridge.resolve(stubPlugin(), null));
    }

    @Test
    @DisplayName("Resolving against a core without the expected classes yields an empty bridge")
    void testResolveAgainstIncompatibleCore() {
        // The stub's classloader has no MCIdentity types, so every lookup misses
        // and the bridge must report that rather than throwing at enable time.
        assertEquals(Optional.empty(), MCIdentityBridge.resolve(stubPlugin(), stubPlugin()));
    }

    @Test
    @DisplayName("The unavailable source degrades to an empty identity")
    void testUnavailableSourceDegrades() {
        IdentitySource source = IdentitySource.unavailable();

        assertFalse(source.isReady(), "an unbound source is never ready");
        assertEquals(Optional.empty(), source.activeIdentity(UUID.randomUUID()).join());
        assertEquals(Optional.empty(), source.activeIdentity(null).join());
    }

    @Test
    @DisplayName("The bridge is reached only through the platform-free contract")
    void testBridgeImplementsContract() {
        assertTrue(IdentitySource.class.isAssignableFrom(MCIdentityBridge.class),
                "the bridge must be consumable as the pure IdentitySource contract");
    }
}
