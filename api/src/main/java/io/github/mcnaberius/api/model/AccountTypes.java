package io.github.mcnaberius.api.model;

/**
 * Well-known {@code accountType} values used to identify a membership account.
 * <p>
 * A membership account is keyed by an account type plus an account UUID, and the
 * type string is free-form. Any plugin can define its own account type to give
 * its entities their own memberships — for example a clan plugin can store
 * memberships under the type {@code "clan"} keyed by the clan UUID, and a guild
 * plugin under {@code "guild"} keyed by the guild UUID. The constants here name
 * the types with agreed-upon semantics so every module and third-party consumer
 * spells them identically.
 */
public final class AccountTypes {

    /**
     * Accounts owned by the player. The account UUID is the
     * <strong>player UUID</strong>.
     * <p>
     * MCMembership keys every player's memberships here. MCIdentity keeps one
     * character per player UUID, wearing one profession at a time, so the
     * profession worn never changes the account.
     * </p>
     */
    public static final String PLAYER = "player";

    private AccountTypes() {
    }
}
