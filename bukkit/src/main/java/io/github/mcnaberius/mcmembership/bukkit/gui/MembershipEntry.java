package io.github.mcnaberius.mcmembership.bukkit.gui;

import java.time.Instant;

/**
 * One row of the membership GUI: an active membership of the viewing player,
 * resolved asynchronously before the GUI is opened.
 *
 * @param type      the display name of the title
 * @param endedTime when the membership expires, or {@code null} when permanent
 * @param texture   the base64 head texture of the title, or {@code null}
 */
public record MembershipEntry(
    String type,
    Instant endedTime,
    String texture
) {}
