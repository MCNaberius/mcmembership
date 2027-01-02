package io.github.mcnaberius.mcmembership.bukkit;

import io.github.mcnaberius.mcmembership.bukkit.commands.MembershipPermissions;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the {@code plugin.yml} of the universal jar against the code it ships with.
 */
class PluginDescriptorTest {

    private final YamlConfiguration descriptor = YamlConfiguration.loadConfiguration(new InputStreamReader(
            getClass().getResourceAsStream("/plugin.yml"), StandardCharsets.UTF_8));

    @Test
    @DisplayName("The main class is a concrete JavaPlugin")
    void testMainClass() throws ClassNotFoundException {
        // Not initialized: MCLibs, which it uses, is not on this class path.
        Class<?> main = Class.forName(descriptor.getString("main"), false, getClass().getClassLoader());

        assertTrue(JavaPlugin.class.isAssignableFrom(main), "plugin must extend JavaPlugin");
        assertTrue(Modifier.isPublic(main.getModifiers()), "plugin must be public");
        assertFalse(Modifier.isAbstract(main.getModifiers()), "plugin must be instantiable");
        assertTrue(descriptor.getBoolean("folia-supported"));
    }

    @Test
    @DisplayName("Only MCLibs is required; MCAgents is optional")
    void testDependencies() {
        // A hard 'depend' stops the server loading this plugin on a machine without that plugin.
        assertEquals(List.of("MCLibs"), descriptor.getStringList("depend"));
        assertEquals(List.of("MCAgents", "MCMultiverse", "MCRealm"), descriptor.getStringList("softdepend"));
    }

    @Test
    @DisplayName("Every permission node the code checks is declared, with its default and under a wildcard")
    void testPermissionNodesDeclared() {
        // A node checked in code but missing here gets Bukkit's implicit op
        // default, so an operator can neither see nor grant it.
        assertEquals(MembershipPermissions.USE + ";" + MembershipPermissions.VERSION
                        + ";mcnaberius.mcmembership.command.ask;mcnaberius.mcmembership.command.chat"
                        + ";mcnaberius.mcmembership.command.log;" + String.join(";", MembershipPermissions.TITLES,
                        MembershipPermissions.TITLE_CREATE, MembershipPermissions.TITLE_RENAME,
                        MembershipPermissions.TITLE_DISPLAY, MembershipPermissions.TITLE_TEXTURE,
                        MembershipPermissions.TITLE_DELETE, MembershipPermissions.TITLE_HOLDERS,
                        MembershipPermissions.LIST, MembershipPermissions.HISTORY, MembershipPermissions.RECEIVED,
                        MembershipPermissions.TITLE_HISTORY, MembershipPermissions.GRANT, MembershipPermissions.REVOKE),
                descriptor.getString("commands.membership.permission"));
        assertEquals("op", descriptor.getString("permissions." + MembershipPermissions.VERSION + ".default"));
        assertNode(MembershipPermissions.USE, MembershipPermissions.WILDCARD);
        assertNode("mcnaberius.mcmembership.command.ask", MembershipPermissions.WILDCARD);
        assertNode("mcnaberius.mcmembership.command.chat", MembershipPermissions.WILDCARD);
        assertNode("mcnaberius.mcmembership.tool.get_my_memberships", "mcnaberius.mcmembership.tool.*");
        assertNode("mcnaberius.mcmembership.tool.check_my_membership", "mcnaberius.mcmembership.tool.*");
        assertNode(MembershipPermissions.TITLES, MembershipPermissions.WILDCARD);
        assertNode(MembershipPermissions.HISTORY, MembershipPermissions.WILDCARD);
        // The operator nodes: a wildcard with default true would hand them to everyone.
        assertEquals("op", descriptor.getString("permissions.mcnaberius.mcmembership.tool.*.default"));
        assertEquals("op", descriptor.getString("permissions.mcnaberius.mcmembership.tool.give_title.default"));
        assertEquals("op", descriptor.getString("permissions." + MembershipPermissions.GRANT + ".default"));
    }

    private void assertNode(String node, String parent) {
        assertTrue(descriptor.getBoolean("permissions." + node + ".default"), node + " must default to true");
        assertTrue(descriptor.getBoolean("permissions." + parent + ".children." + node),
                parent + " must list " + node);
    }
}
