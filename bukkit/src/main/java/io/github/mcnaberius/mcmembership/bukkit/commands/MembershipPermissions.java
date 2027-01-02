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

    /** {@code /membership titles}. Defaults to {@code true}. */
    public static final String TITLES = "mcnaberius.mcmembership.command.titles";

    /** {@code /membership title create}, and the rest below, default to {@code op}. */
    public static final String TITLE_CREATE = "mcnaberius.mcmembership.command.title.create";

    /** {@code /membership title rename}. */
    public static final String TITLE_RENAME = "mcnaberius.mcmembership.command.title.rename";

    /** {@code /membership title display}. */
    public static final String TITLE_DISPLAY = "mcnaberius.mcmembership.command.title.display";

    /** {@code /membership title texture}. */
    public static final String TITLE_TEXTURE = "mcnaberius.mcmembership.command.title.texture";

    /** {@code /membership title delete}. */
    public static final String TITLE_DELETE = "mcnaberius.mcmembership.command.title.delete";

    /** {@code /membership title holders}. */
    public static final String TITLE_HOLDERS = "mcnaberius.mcmembership.command.title.holders";

    /** {@code /membership list}: the titles of any player. */
    public static final String LIST = "mcnaberius.mcmembership.command.list";

    /** {@code /membership history}: the sender's own. Defaults to {@code true}. */
    public static final String HISTORY = "mcnaberius.mcmembership.command.history";

    /** {@code /membership received}: the history of any player. */
    public static final String RECEIVED = "mcnaberius.mcmembership.command.received";

    /** {@code /membership title history}. */
    public static final String TITLE_HISTORY = "mcnaberius.mcmembership.command.title.history";

    /** {@code /membership grant}. */
    public static final String GRANT = "mcnaberius.mcmembership.command.grant";

    /** {@code /membership revoke}. */
    public static final String REVOKE = "mcnaberius.mcmembership.command.revoke";

    /**
     * Parent of every MCMembership node. Defaults to {@code op}.
     */
    public static final String WILDCARD = "mcnaberius.mcmembership.*";

    private MembershipPermissions() {
    }
}
