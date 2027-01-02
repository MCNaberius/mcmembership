package io.github.mcnaberius.mcmembership.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.MembershipReceipt;
import io.github.mcnaberius.mcmembership.api.model.ReceiptCount;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the membership AI tools.
 */
class MembershipToolsTest {

    private static final Instant NOW = Instant.parse("2026-10-25T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID STRANGER = UUID.fromString("00000000-0000-0000-0000-000000000002");

    /** A port with one online player whose account holds the given memberships. */
    private static class FakePort implements MembershipToolPort {
        final AtomicInteger lookups = new AtomicInteger();
        final MembershipToolPort.Snapshot snapshot;

        FakePort(MembershipToolPort.Snapshot snapshot) {
            this.snapshot = snapshot;
        }

        @Override
        public boolean isOnlinePlayer(UUID playerUuid) {
            return PLAYER.equals(playerUuid);
        }

        @Override
        public CompletableFuture<MembershipToolPort.Snapshot> memberships(UUID playerUuid) {
            lookups.incrementAndGet();
            assertEquals(PLAYER, playerUuid, "a tool must only ever look up its caller");
            return CompletableFuture.completedFuture(snapshot);
        }
    }

    private static Membership membership(String type, Instant ended) {
        return new Membership("player", "id", "id", type, ended, NOW);
    }

    private static FakePort portWith(Membership... memberships) {
        return new FakePort(MembershipToolPort.Snapshot.ok("player", List.of(memberships)));
    }

    private static ToolCaller player() {
        return new ToolCaller("player", PLAYER.toString());
    }

    @Test
    @DisplayName("Tools fail closed for anything but an online player")
    void testRejectsNonPlayerCallers() {
        FakePort port = portWith(membership("vip", null));
        AgentTool tool = new GetMyMembershipsTool(port, CLOCK);

        for (ToolCaller caller : List.of(
                new ToolCaller("server", PLAYER.toString()),
                new ToolCaller("player", "not-a-uuid"),
                new ToolCaller("player", STRANGER.toString()),
                new ToolCaller(null, null))) {
            assertEquals(AbstractMembershipTool.NOT_A_PLAYER, tool.execute(Map.of(), caller).join(),
                    "caller " + caller + " must be rejected");
        }
        assertEquals(AbstractMembershipTool.NOT_A_PLAYER, tool.execute(Map.of(), null).join());
        assertEquals(0, port.lookups.get(), "a rejected caller must never reach the lookup");
    }

    @Test
    @DisplayName("A history says how often, from whom and how each time ended")
    void historyIsReadable() {
        List<ReceiptCount> counts = List.of(new ReceiptCount("player", "id", "t", "vip", 2, NOW, NOW.plusSeconds(60)),
                new ReceiptCount("player", "id", "u", "gold", 1, NOW, NOW));
        List<MembershipReceipt> receipts = List.of(
                new MembershipReceipt("player", "id", "t", "vip", NOW, null, null, null, "Alex"),
                new MembershipReceipt("player", "id", "u", "gold", NOW, NOW, NOW, "expired", null));
        String date = EndTime.date(NOW);

        assertEquals("How often:\n- vip: 2 times, first " + date + ", last " + EndTime.date(NOW.plusSeconds(60))
                + "\n- gold: once, " + date + "\nLatest:\n- " + date + ": vip from Alex, permanent, still held\n- "
                + date + ": gold, until " + date + ", expired " + date, HistoryText.ofAccount(counts, receipts));
        assertEquals("No title was received yet.", HistoryText.ofAccount(List.of(), List.of()));
        assertTrue(HistoryText.ofTitle(counts, receipts, (type, uuid) -> "Steve").contains("- Steve: 2 times"));
    }

    @Test
    @DisplayName("get_my_memberships lists active memberships with expiry and drops expired ones")
    void testListsMemberships() {
        AgentTool tool = new GetMyMembershipsTool(portWith(
                membership("vip", NOW.plus(Duration.ofDays(6).plusHours(3))),
                membership("champion", null),
                membership("old", NOW.minusSeconds(1))), CLOCK);

        String answer = tool.execute(Map.of(), player()).join();

        assertTrue(answer.startsWith("Active memberships on your player account (2):"), answer);
        assertTrue(answer.contains("- champion: permanent"), answer);
        assertTrue(answer.matches("(?s).*- vip: until \\d+ \\w+ 2026, \\d\\d:\\d\\d \\S+ \\(6 days 3 hours left\\).*"), answer);
        assertFalse(answer.contains("old"), answer);
    }

    @Test
    @DisplayName("check_my_membership answers yes or no for one type, case-insensitively")
    void testChecksOneType() {
        AgentTool tool = new CheckMyMembershipTool(portWith(
                membership("VIP", NOW.plus(Duration.ofHours(2)))), CLOCK);

        String yes = tool.execute(Map.of("type", "vip"), player()).join();
        assertTrue(yes.startsWith("Yes."), yes);
        assertTrue(yes.contains("(2 hours left)"), yes);

        String no = tool.execute(Map.of("type", "mvp"), player()).join();
        assertTrue(no.startsWith("No."), no);
        assertTrue(no.contains("VIP"), no);

        assertTrue(tool.execute(Map.of(), player()).join().startsWith("Error: Missing 'type'"));
    }

    @Test
    @DisplayName("Lookup states and failures become readable answers, never exceptions")
    void testDegradesToAnswers() {
        AgentTool notReady = new GetMyMembershipsTool(
                new FakePort(MembershipToolPort.Snapshot.notReady("player")), CLOCK);
        assertTrue(notReady.execute(Map.of(), player()).join().startsWith("Error: Memberships are not ready"));

        AgentTool noAccount = new GetMyMembershipsTool(
                new FakePort(MembershipToolPort.Snapshot.noAccount("player")), CLOCK);
        assertTrue(noAccount.execute(Map.of(), player()).join().startsWith("You have no player account"));

        AgentTool failing = new GetMyMembershipsTool(new FakePort(null) {
            @Override
            public CompletableFuture<MembershipToolPort.Snapshot> memberships(UUID playerUuid) {
                return CompletableFuture.failedFuture(new IllegalStateException("db down"));
            }
        }, CLOCK);
        assertEquals(AbstractMembershipTool.LOOKUP_FAILED, failing.execute(Map.of(), player()).join());
    }

    @Test
    @DisplayName("Every parameter schema is valid JSON describing an object")
    void testSchemasAreValidJson() {
        FakePort port = portWith();
        for (AgentTool tool : MembershipTools.all(port, null)) {
            String schema = tool.getParametersJsonSchema();
            assertDoesNotThrow(() -> new JsonChecker(schema).check(), tool.getName() + ": " + schema);
            assertTrue(schema.replace(" ", "").startsWith("{\"type\":\"object\""), schema);
            assertEquals(MembershipTools.CATEGORY_ID, tool.getCategories().getFirst());
            assertTrue(tool.getName().matches("[a-z]+(_[a-z]+)*"), "name must be snake_case");
        }
    }

    /** A minimal strict JSON syntax checker, so the test needs only the JDK. */
    private static final class JsonChecker {
        private final String s;
        private int i;

        JsonChecker(String s) {
            this.s = s;
        }

        void check() {
            value();
            ws();
            if (i != s.length()) {
                throw new IllegalArgumentException("trailing content at " + i);
            }
        }

        private void value() {
            ws();
            char c = peek();
            switch (c) {
                case '{' -> object();
                case '[' -> array();
                case '"' -> string();
                case 't' -> literal("true");
                case 'f' -> literal("false");
                case 'n' -> literal("null");
                default -> number();
            }
        }

        private void object() {
            expect('{');
            ws();
            if (peek() == '}') {
                i++;
                return;
            }
            do {
                ws();
                string();
                ws();
                expect(':');
                value();
                ws();
            } while (tryConsume(','));
            expect('}');
        }

        private void array() {
            expect('[');
            ws();
            if (peek() == ']') {
                i++;
                return;
            }
            do {
                value();
                ws();
            } while (tryConsume(','));
            expect(']');
        }

        private void string() {
            expect('"');
            while (peek() != '"') {
                if (s.charAt(i++) == '\\') {
                    i++;
                }
            }
            i++;
        }

        private void number() {
            int start = i;
            while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) {
                i++;
            }
            if (start == i) {
                throw new IllegalArgumentException("unexpected character at " + i);
            }
        }

        private void literal(String word) {
            if (!s.startsWith(word, i)) {
                throw new IllegalArgumentException("expected " + word + " at " + i);
            }
            i += word.length();
        }

        private void ws() {
            while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
                i++;
            }
        }

        private char peek() {
            if (i >= s.length()) {
                throw new IllegalArgumentException("unexpected end");
            }
            return s.charAt(i);
        }

        private void expect(char c) {
            if (peek() != c) {
                throw new IllegalArgumentException("expected " + c + " at " + i);
            }
            i++;
        }

        private boolean tryConsume(char c) {
            if (i < s.length() && s.charAt(i) == c) {
                i++;
                return true;
            }
            return false;
        }
    }
}
