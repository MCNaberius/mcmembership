package io.github.mcnaberius.mcmembership.bukkit.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests for parsing the {@code types} texture section and its default fallback.
 */
class MembershipTypeTexturesTest {

    private static YamlConfiguration load(String yaml) {
        YamlConfiguration config = new YamlConfiguration();
        try {
            config.loadFromString(yaml);
        } catch (InvalidConfigurationException e) {
            throw new IllegalArgumentException(e);
        }
        return config;
    }

    @Test
    @DisplayName("configured types resolve their own texture, others fall back to default")
    void testFallbackToDefault() {
        MembershipTypeTextures textures = MembershipTypeTextures.parse(load("""
                types:
                  default: texture-default
                  vip: texture-vip
                  mvp: texture-mvp
                """));

        assertEquals("texture-vip", textures.textureFor("vip"));
        assertEquals("texture-vip", textures.textureFor("VIP"), "lookup is case-insensitive");
        assertEquals("texture-mvp", textures.textureFor("mvp"));
        assertEquals("texture-default", textures.textureFor("zombie_slayer"),
                "unlisted types use the default texture");
    }

    @Test
    @DisplayName("without a default entry, unlisted types resolve to null")
    void testNoDefault() {
        MembershipTypeTextures textures = MembershipTypeTextures.parse(load("""
                types:
                  vip: texture-vip
                """));

        assertEquals("texture-vip", textures.textureFor("vip"));
        assertNull(textures.textureFor("champion"));
    }

    @Test
    @DisplayName("a missing types section resolves every type to null")
    void testMissingSection() {
        MembershipTypeTextures textures = MembershipTypeTextures.parse(load("enable: true"));
        assertNull(textures.textureFor("vip"));
    }
}
