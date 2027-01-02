package io.github.mcnaberius.mcmembership.common;

import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.Title;

/** Hears of every saved change of a membership made on this server, on the thread that saved it. */
public interface MembershipListener {

    /** Does nothing. */
    MembershipListener NONE = new MembershipListener() {
        @Override
        public void granted(Membership membership, Title title) {
        }

        @Override
        public void revoked(String accountType, String accountUuid, Title title) {
        }

        @Override
        public void expired(Membership membership, Title title) {
        }
    };

    /**
     * @param membership what was given, or given again with another end
     * @param title      its title
     */
    void granted(Membership membership, Title title);

    /**
     * @param accountType the account type
     * @param accountUuid the account UUID
     * @param title       the title that was taken away
     */
    void revoked(String accountType, String accountUuid, Title title);

    /**
     * @param membership what has ended
     * @param title      its title
     */
    void expired(Membership membership, Title title);
}
