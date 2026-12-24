package io.github.mcnaberius.mcmembership.bukkit.gui;

import java.time.Instant;

/**
 * One row of the membership GUI: an active membership of the viewing player,
 * resolved asynchronously before the GUI is opened.
 *
 * @param type      the membership type (e.g. {@code vip}, {@code mvp}, or a
 *                  title such as {@code zombie_slayer})
 * @param endedTime when the membership expires, or {@code null} when permanent
 * @param texture   the base64 head texture resolved for the type, or {@code null}
 */
public record MembershipEntry(
    String type,
    Instant endedTime,
    String texture
) {}
