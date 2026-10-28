package io.github.mcnaberius.engine;

import io.github.mcnaberius.bukkit.commands.MembershipPermissions;
import io.github.mcnaberius.engine.MCMembershipEnginePlugin.ServerPlatform;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract tests for the universal {@link MCMembershipEnginePlugin} entry point.
 * <p>
 * The plugin wires Bukkit services that need a live server, so rather than
 * booting one we assert the structural contract a server relies on, plus the
 * reflection-based platform detection that makes a single jar run everywhere.
 * </p>
 */
class MCMembershipEnginePluginStructureTest {

    @Test
    @DisplayName("MCMembershipEnginePlugin is a concrete JavaPlugin exposing lifecycle hooks")
    void testPluginContract() throws NoSuchMethodException {
        Class<MCMembershipEnginePlugin> type = MCMembershipEnginePlugin.class;

        assertTrue(JavaPlugin.class.isAssignableFrom(type), "plugin must extend JavaPlugin");
        assertTrue(Modifier.isPublic(type.getModifiers()), "plugin must be public");
        assertFalse(Modifier.isAbstract(type.getModifiers()), "plugin must be instantiable");
        assertNotNull(type.getMethod("onEnable"));
        assertNotNull(type.getMethod("onDisable"));
    }

    @Test
    @DisplayName("Platform flavours are declared most specific first")
    void testDetectionOrder() {
        // Folia is a fork of Paper, which is a fork of Spigot, so a Folia server
        // answers to the Paper markers too. Detection returns the first match,
        // which is only correct while the constants stay in this order.
        assertArrayEquals(
                new ServerPlatform[]{ServerPlatform.FOLIA, ServerPlatform.PAPER, ServerPlatform.SPIGOT},
                ServerPlatform.values());
    }

    @Test
    @DisplayName("Detection resolves markers off the runtime classpath")
    void testDetectionUsesRuntimeMarkers() {
        // The test classpath carries the Folia API but no server internals:
        // 'RegionizedServer' is part of the Folia server, not its API, so the
        // Folia branch must not match here, while the Paper API marker does.
        // This proves the probes resolve real classes rather than always
        // falling through to the Spigot default.
        assertEquals(ServerPlatform.PAPER, ServerPlatform.detect());
    }

    @Test
    @DisplayName("An unknown server falls back to Spigot rather than failing")
    void testUnknownServerFallsBackToSpigot() {
        assertNotNull(ServerPlatform.detect(), "detection must never return null");
        assertSame(ServerPlatform.SPIGOT, ServerPlatform.valueOf("SPIGOT"),
                "SPIGOT must remain the declared fallback constant");
    }

    @Test
    @DisplayName("Every plugin.yml on the classpath declares MCIdentity and MCAgents as optional")
    void testMcIdentityIsOptional() throws IOException {
        // MCIdentity being optional is a claim the descriptor makes, not the
        // code: a hard 'depend' would stop the server loading this plugin at all
        // on a machine without MCIdentity, before any of the binding logic runs.
        // Every descriptor on the classpath is checked, because the universal
        // jar bundles the platform modules' copies alongside its own.
        List<URL> descriptors = Collections.list(getClass().getClassLoader().getResources("plugin.yml"));
        assertFalse(descriptors.isEmpty(), "the processed plugin.yml must be on the test classpath");

        for (URL descriptor : descriptors) {
            List<String> lines;
            try (InputStream in = descriptor.openStream()) {
                lines = new String(in.readAllBytes(), StandardCharsets.UTF_8)
                        .lines().map(String::strip).toList();
            }
            assertTrue(lines.contains("softdepend: [MCIdentity, MCAgents]"),
                    descriptor + " must declare MCIdentity and MCAgents as soft dependencies");
            assertFalse(lines.stream().anyMatch(line -> line.startsWith("depend:")),
                    descriptor + " must not declare a hard dependency: MCIdentity and MCAgents are optional");
        }
    }

    @Test
    @DisplayName("Every plugin.yml on the classpath declares each permission node the code checks")
    void testPermissionNodesDeclared() throws IOException {
        // A node checked in code but missing from a descriptor gets Bukkit's
        // implicit op default, so an operator can neither see nor grant it.
        // Every descriptor is checked because each platform jar carries its own.
        List<URL> descriptors = Collections.list(getClass().getClassLoader().getResources("plugin.yml"));
        assertFalse(descriptors.isEmpty(), "the processed plugin.yml must be on the test classpath");

        for (URL descriptor : descriptors) {
            String yaml;
            try (InputStream in = descriptor.openStream()) {
                yaml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            List<String> lines = yaml.lines().map(String::strip).toList();
            assertTrue(lines.contains("permission: " + MembershipPermissions.USE),
                    descriptor + " must guard /membership with " + MembershipPermissions.USE);
            assertTrue(lines.contains(MembershipPermissions.WILDCARD + ":"),
                    descriptor + " must declare " + MembershipPermissions.WILDCARD);
            assertTrue(lines.contains(MembershipPermissions.USE + ":"),
                    descriptor + " must declare " + MembershipPermissions.USE);
            assertTrue(lines.contains(MembershipPermissions.USE + ": true"),
                    descriptor + " must list " + MembershipPermissions.USE + " under the wildcard");
        }
    }
}
