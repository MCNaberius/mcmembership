package io.github.mcnaberius.tools;

import io.github.mcnaberius.api.model.Membership;
import io.github.mcpaimon.mcagents.api.model.AIAccount;
import io.github.mcpaimon.mcagents.tools.AITool;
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
 * Tests the membership AI tools and the reflective MCAgents adapter.
 * <p>
 * The adapter is checked against fixtures carrying the real MCAgents names, so
 * a proxy that would not satisfy {@code AITool} fails here rather than at
 * registration on a live server.
 * </p>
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
        return new Membership("identity", "id", type, ended, NOW);
    }

    private static FakePort portWith(Membership... memberships) {
        return new FakePort(MembershipToolPort.Snapshot.ok("identity", List.of(memberships)));
    }

    private static ToolCaller player() {
        return new ToolCaller("player", PLAYER.toString());
    }

    @Test
    @DisplayName("Tools fail closed for anything but an online player")
    void testRejectsNonPlayerCallers() {
        FakePort port = portWith(membership("vip", null));
        PluginTool tool = new GetMyMembershipsTool(port, CLOCK);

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
    @DisplayName("get_my_memberships lists active memberships with expiry and drops expired ones")
    void testListsMemberships() {
        PluginTool tool = new GetMyMembershipsTool(portWith(
                membership("vip", NOW.plus(Duration.ofDays(6).plusHours(3))),
                membership("champion", null),
                membership("old", NOW.minusSeconds(1))), CLOCK);

        String answer = tool.execute(Map.of(), player()).join();

        assertTrue(answer.startsWith("Active memberships on your identity account (2):"), answer);
        assertTrue(answer.contains("- champion: permanent (never expires)"), answer);
        assertTrue(answer.contains("- vip: expires 2026-10-31T15:00:00Z (in 6d 3h)"), answer);
        assertFalse(answer.contains("old"), answer);
    }

    @Test
    @DisplayName("check_my_membership answers yes or no for one type, case-insensitively")
    void testChecksOneType() {
        PluginTool tool = new CheckMyMembershipTool(portWith(
                membership("VIP", NOW.plus(Duration.ofHours(2)))), CLOCK);

        String yes = tool.execute(Map.of("type", "vip"), player()).join();
        assertTrue(yes.startsWith("Yes."), yes);
        assertTrue(yes.contains("(in 2h 0m)"), yes);

        String no = tool.execute(Map.of("type", "mvp"), player()).join();
        assertTrue(no.startsWith("No."), no);
        assertTrue(no.contains("VIP"), no);

        assertTrue(tool.execute(Map.of(), player()).join().startsWith("Error: Missing 'type'"));
    }

    @Test
    @DisplayName("Lookup states and failures become readable answers, never exceptions")
    void testDegradesToAnswers() {
        PluginTool notReady = new GetMyMembershipsTool(
                new FakePort(MembershipToolPort.Snapshot.notReady("identity")), CLOCK);
        assertTrue(notReady.execute(Map.of(), player()).join().startsWith("Error: The identity system"));

        PluginTool noAccount = new GetMyMembershipsTool(
                new FakePort(MembershipToolPort.Snapshot.noAccount("identity")), CLOCK);
        assertTrue(noAccount.execute(Map.of(), player()).join().startsWith("You have no active identity"));

        PluginTool failing = new GetMyMembershipsTool(new FakePort(null) {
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
        for (PluginTool tool : List.of(new GetMyMembershipsTool(port), new CheckMyMembershipTool(port))) {
            String schema = tool.getParametersJsonSchema();
            assertDoesNotThrow(() -> new JsonChecker(schema).check(), tool.getName() + ": " + schema);
            assertTrue(schema.replace(" ", "").startsWith("{\"type\":\"object\""), schema);
            assertTrue(tool.getName().matches("[a-z]+(_[a-z]+)*"), "name must be snake_case");
        }
    }

    @Test
    @DisplayName("The adapter implements AITool and forwards every call with the caller read off AIAccount")
    void testAdapterMapsCalls() throws Exception {
        PluginTool local = new CheckMyMembershipTool(portWith(membership("vip", null)), CLOCK);
        Object proxy = MCAgentsToolAdapter.adapt(getClass().getClassLoader(), local);

        AITool tool = assertInstanceOf(AITool.class, proxy);
        assertEquals("check_my_membership", tool.getName());
        assertEquals(local.getDescription(), tool.getDescription());
        assertEquals(local.getParametersJsonSchema(), tool.getParametersJsonSchema());
        assertEquals(List.of("membership"), tool.getCategories());

        AIAccount player = new AIAccount("player", PLAYER.toString(), 1, "token", NOW, NOW);
        assertTrue(tool.execute(Map.of("type", "vip"), player).join().startsWith("Yes."));

        AIAccount server = new AIAccount("server", PLAYER.toString(), 1, "token", NOW, NOW);
        assertEquals(AbstractMembershipTool.NOT_A_PLAYER, tool.execute(Map.of("type", "vip"), server).join());
        assertTrue(tool.execute(null, player).join().startsWith("Error: Missing 'type'"));

        assertEquals(tool, tool);
        assertNotEquals(tool, MCAgentsToolAdapter.adapt(getClass().getClassLoader(), local));
        assertEquals(System.identityHashCode(tool), tool.hashCode());
        assertTrue(tool.toString().contains("check_my_membership"));
    }

    @Test
    @DisplayName("A classloader without MCAgents is a ClassNotFoundException, not a crash")
    void testAdapterNeedsMcAgents() {
        ClassLoader empty = new ClassLoader(null) { };
        assertThrows(ClassNotFoundException.class,
                () -> MCAgentsToolAdapter.adapt(empty, new GetMyMembershipsTool(portWith())));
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
