package io.github.mcnaberius.mcmembership.bukkit.config;

import org.bukkit.configuration.ConfigurationSection;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * The per-membership-type head textures from the {@code types} section of
 * {@code config.yml}:
 * <pre>{@code
 * types:
 *   default: <base64>
 *   vip: <base64>
 *   mvp: <base64>
 * }</pre>
 * The {@code default} entry is the fallback texture for every membership type
 * that has no texture of its own, so new types (for example titles such as
 * {@code zombie_slayer}) render without any configuration change.
 */
public final class MembershipTypeTextures {

    /** The reserved type key whose texture backs every unlisted type. */
    public static final String DEFAULT_KEY = "default";

    private final Map<String, String> textures;

    private MembershipTypeTextures(Map<String, String> textures) {
        this.textures = textures;
    }

    /**
     * Reads the {@code types} section.
     *
     * @param config the root configuration (the section named {@code types} is read)
     * @return the parsed textures (possibly empty, never {@code null})
     */
    public static MembershipTypeTextures parse(ConfigurationSection config) {
        Map<String, String> textures = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection("types");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                String texture = section.getString(key);
                if (texture != null && !texture.isBlank()) {
                    textures.put(key.trim().toLowerCase(Locale.ROOT), texture);
                }
            }
        }
        return new MembershipTypeTextures(textures);
    }

    /**
     * Resolves the texture for a membership type, falling back to the
     * {@code default} entry when the type has none configured.
     *
     * @param membershipType the membership type (case-insensitive)
     * @return the base64 texture, or {@code null} when neither the type nor a
     *         default texture is configured
     */
    public String textureFor(String membershipType) {
        String texture = textures.get(membershipType.toLowerCase(Locale.ROOT));
        return texture != null ? texture : textures.get(DEFAULT_KEY);
    }
}
