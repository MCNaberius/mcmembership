package io.github.mcnaberius.mcmembership.common;

import io.github.mcengine.mclibs.common.log.LogDraft;
import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.Title;

import java.util.List;
import java.util.Objects;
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
        // A write that found nothing to change, such as a taken name.
        if (Boolean.FALSE.equals(answer)) {
            return null;
        }
        return switch (method) {
            case "addOrUpdateMembership" -> of("membership.given", arguments)
                    .with("ends", arguments[3]).with("given_by", arguments[4]);
            case "revokeMembership" -> of("membership.revoked", arguments);
            case "expireMemberships" -> expired((List<?>) answer);
            case "createTitle" -> title("title.created", (Title) arguments[0]);
            case "updateTitle" -> updated((Title) arguments[0], (Title) arguments[1]);
            case "deleteTitle" -> title("title.deleted", (Title) arguments[0]);
            default -> null;
        };
    }

    private static LogDraft of(String type, Object[] arguments) {
        Title title = (Title) arguments[2];
        return LogDraft.audit(type).account((String) arguments[0], UUID.fromString((String) arguments[1]))
                .with("membership", title.name()).with("title_id", title.id())
                .with("display_name", title.displayName());
    }

    private static LogDraft title(String type, Title title) {
        return LogDraft.audit(type).with("title", title.name()).with("title_id", title.id());
    }

    private static LogDraft updated(Title before, Title after) {
        if (!before.name().equals(after.name())) {
            return title("title.renamed", after).with("from", before.name());
        }
        return title("title.updated", after).with("changed",
                Objects.equals(before.texture(), after.texture()) ? "display_name" : "texture");
    }

    private static LogDraft expired(List<?> ended) {
        LogDraft all = null;
        for (Object row : ended == null ? List.of() : ended) {
            Membership membership = (Membership) row;
            LogDraft one = LogDraft.audit("membership.expired")
                    .account(membership.accountType(), UUID.fromString(membership.accountUuid()))
                    .with("membership", membership.type()).with("title_id", membership.titleId())
                    .with("ends", membership.endedTime());
            all = all == null ? one : all.also(one);
        }
        return all;
    }
}
