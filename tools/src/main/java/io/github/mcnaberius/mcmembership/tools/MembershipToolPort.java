package io.github.mcnaberius.mcmembership.tools;

import io.github.mcnaberius.mcmembership.api.model.Membership;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * What the membership tools need from the running plugin, in plain Java types.
 * <p>
 * The bukkit layer implements this over the plugin's provider and account
 * source, so the tools never see a server type and never decide which account
 * a player's memberships belong to.
 * </p>
 */
public interface MembershipToolPort {

    /**
     * Reports whether a player with this UUID is online on this server.
     *
     * @param playerUuid the player to check
     * @return {@code true} when the player is online
     */
    boolean isOnlinePlayer(UUID playerUuid);

    /**
     * Loads the active memberships of the account an online player's
     * memberships belong to. Never runs database work on the calling thread.
     *
     * @param playerUuid the player whose own account is looked up
     * @return a future completing with the lookup result
     */
    CompletableFuture<Snapshot> memberships(UUID playerUuid);

    /**
     * How a lookup ended.
     */
    enum Status {
        /** The account resolved and its memberships were loaded. */
        OK,
        /** The account system is still coming up, or the plugin is disabled. */
        NOT_READY,
        /** The player currently has no account under this server's binding. */
        NO_ACCOUNT
    }

    /**
     * The result of {@link #memberships(UUID)}.
     *
     * @param status      how the lookup ended
     * @param accountType the membership account type of this server's binding,
     *                    used only to word the answer
     * @param memberships the account's memberships, empty unless {@code status} is {@code OK}
     */
    record Snapshot(Status status, String accountType, List<Membership> memberships) {

        /**
         * Normalises the fields.
         */
        public Snapshot {
            Objects.requireNonNull(status, "status");
            accountType = accountType == null ? "membership" : accountType;
            memberships = memberships == null ? List.of() : List.copyOf(memberships);
        }

        /**
         * A loaded account.
         *
         * @param accountType the account type
         * @param memberships the account's memberships
         * @return the snapshot
         */
        public static Snapshot ok(String accountType, List<Membership> memberships) {
            return new Snapshot(Status.OK, accountType, memberships);
        }

        /**
         * A lookup that could not run yet.
         *
         * @param accountType the account type
         * @return the snapshot
         */
        public static Snapshot notReady(String accountType) {
            return new Snapshot(Status.NOT_READY, accountType, List.of());
        }

        /**
         * A player with no account under the active binding.
         *
         * @param accountType the account type
         * @return the snapshot
         */
        public static Snapshot noAccount(String accountType) {
            return new Snapshot(Status.NO_ACCOUNT, accountType, List.of());
        }
    }
}
