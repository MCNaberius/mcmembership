package io.github.mcnaberius.mcmembership.common;

import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.common.log.PluginLog;
import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import org.junit.jupiter.api.Test;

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
        storage.addOrUpdateMembership("player", PLAYER.toString(), "vip", Instant.EPOCH);
        storage.archiveMembership("player", PLAYER.toString(), "vip");
        answer = List.of();
        storage.getActiveMemberships("player", PLAYER.toString());

        assertEquals(String.join("\n",
            "membership.given player {membership=vip, ends=1970-01-01T00:00:00Z, result=done}",
            "membership.revoked player {membership=vip, result=done}"), String.join("\n", written));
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
