package io.github.mcnaberius.mcmembership.common;

import io.github.mcengine.mclibs.common.log.LogDraft;

import java.util.UUID;

/** Says what a change of the memberships writes to the log. */
public final class MembershipLogEntries {

    private MembershipLogEntries() {
    }

    /**
     * Describes a call of the storage.
     *
     * @param method    The function of the storage.
     * @param arguments What it was called with.
     * @param answer    What it answered; null when it answered nothing or failed.
     * @return What changed, or null when the call only reads.
     */
    public static LogDraft describe(String method, Object[] arguments, Object answer) {
        return switch (method) {
            case "addOrUpdateMembership" -> of("membership.given", arguments).with("ends", arguments[3]);
            case "archiveMembership" -> of("membership.revoked", arguments);
            default -> null;
        };
    }

    private static LogDraft of(String type, Object[] arguments) {
        return LogDraft.audit(type).account((String) arguments[0], UUID.fromString((String) arguments[1]))
                .with("membership", arguments[2]);
    }
}
