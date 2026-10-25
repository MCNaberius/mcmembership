package io.github.mcnaberius.foliamc;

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
 * Contract tests for the Folia {@link MCMembershipPlugin} entry point.
 * <p>
 * The plugin wires Bukkit/Folia services that need a live server, so rather than
 * booting one we assert the structural contract a server relies on: a concrete,
 * public {@link JavaPlugin} that declares the enable/disable lifecycle hooks.
 * </p>
 */
class MCMembershipPluginStructureTest {

    @Test
    @DisplayName("MCMembershipPlugin is a concrete JavaPlugin exposing lifecycle hooks")
    void testPluginContract() throws NoSuchMethodException {
        Class<MCMembershipPlugin> type = MCMembershipPlugin.class;

        assertTrue(JavaPlugin.class.isAssignableFrom(type), "plugin must extend JavaPlugin");
        assertTrue(Modifier.isPublic(type.getModifiers()), "plugin must be public");
        assertFalse(Modifier.isAbstract(type.getModifiers()), "plugin must be instantiable");
        assertNotNull(type.getMethod("onEnable"));
        assertNotNull(type.getMethod("onDisable"));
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
}
