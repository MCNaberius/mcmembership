package io.github.mcnaberius.mcmembership.bukkit.commands;

/**
 * The permission nodes MCMembership checks, named once so the command handler
 * and {@code plugin.yml} cannot drift apart.
 * <p>
 * Every node is declared in {@code plugin.yml} with a
 * description and a default, and listed as a child of {@link #WILDCARD}.
 * </p>
 */
public final class MembershipPermissions {

    /**
     * {@code /membership} — open the GUI of the sender's own membership
     * account. Player-facing: it only reads the sender's own memberships, so it
     * defaults to {@code true} and exists so an operator can revoke it.
     */
    public static final String USE = "mcnaberius.mcmembership.command.use";

    /**
     * Check for a newer version with {@code /membership version check}.
     */
    public static final String VERSION = "mcnaberius.mcmembership.command.version";

    /**
     * Parent of every MCMembership node. Defaults to {@code op}.
     */
    public static final String WILDCARD = "mcnaberius.mcmembership.*";

    private MembershipPermissions() {
    }
}
