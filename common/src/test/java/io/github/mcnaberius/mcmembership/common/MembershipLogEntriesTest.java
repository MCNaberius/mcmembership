package io.github.mcnaberius.mcmembership.common;

import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.common.log.PluginLog;
import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import org.junit.jupiter.api.Test;

import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.Title;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks which changes reach the log, and that nothing secret does. */
class MembershipLogEntriesTest {

    private static final UUID PLAYER = new UUID(0, 1);

    private final List<String> written = new ArrayList<>();
    private final IMembershipDatabase storage = PluginLog.to(this::write).observe(IMembershipDatabase.class, fake(), MembershipLogEntries::describe);
    private Object answer;

    @Test
    void changesAreWrittenAndReadsAreNot() {
        Title vip = new Title("t1", "vip", "VIP", null, Instant.EPOCH);
        Title gold = new Title("t1", "gold", "VIP", null, Instant.EPOCH);
        storage.createTitle(vip);
        storage.updateTitle(vip, gold);
        storage.addOrUpdateMembership("player", PLAYER.toString(), vip, Instant.EPOCH, "Alex");
        storage.revokeMembership("player", PLAYER.toString(), vip);
        storage.deleteTitle(gold);
        answer = List.of(new Membership("player", PLAYER.toString(), "t1", "vip", Instant.EPOCH, Instant.EPOCH));
        storage.expireMemberships(Instant.EPOCH);
        storage.getActiveMemberships("player", PLAYER.toString());
        // A write that found nothing to change is not one.
        answer = false;
        storage.createTitle(vip);

        assertEquals(String.join("\n",
            "title.created {title=vip, title_id=t1, result=done}",
            "title.renamed {title=gold, title_id=t1, from=vip, result=done}",
            "membership.given player {membership=vip, title_id=t1, display_name=VIP, ends=1970-01-01T00:00:00Z, given_by=Alex, result=done}",
            "membership.revoked player {membership=vip, title_id=t1, display_name=VIP, result=done}",
            "title.deleted {title=gold, title_id=t1, result=done}",
            "membership.expired player {membership=vip, title_id=t1, ends=1970-01-01T00:00:00Z, result=done}"),
            String.join("\n", written));
    }

    /** A storage that answers every call with {@link #answer}. */
    private IMembershipDatabase fake() {
        return (IMembershipDatabase) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{IMembershipDatabase.class},
            (proxy, method, arguments) -> method.getReturnType() == CompletableFuture.class
                ? CompletableFuture.completedFuture(answer) : answer);
    }

    private void write(LogEntry entry) {
        String player = PLAYER.equals(entry.playerId()) ? " player" : "";
        written.add(entry.type() + player + " " + entry.attributes());
    }
}
