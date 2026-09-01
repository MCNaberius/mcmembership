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
     * Accounts owned by an MCIdentity identity. The account UUID is the
     * <strong>identity UUID</strong> (never the base player UUID), so each
     * identity a player owns keeps its own separate memberships.
     */
    public static final String IDENTITY = "identity";

    /**
     * Accounts owned by the raw player account. The account UUID is the
     * <strong>player UUID</strong>.
     * <p>
     * This is the binding used when MCIdentity is not installed: with no
     * identity to key to, a player's memberships belong to the player. A server
     * that later installs MCIdentity keeps these records — they simply stop
     * being the account the plugin reads, because the binding is chosen once at
     * enable time and never mixed.
     * </p>
     */
    public static final String PLAYER = "player";

    private AccountTypes() {
    }
}
