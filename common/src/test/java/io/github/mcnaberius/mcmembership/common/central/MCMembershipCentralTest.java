package io.github.mcnaberius.mcmembership.common.central;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.MembershipReceipt;
import io.github.mcnaberius.mcmembership.api.model.ReceiptCount;
import io.github.mcnaberius.mcmembership.api.model.ReceiptFilter;
import io.github.mcnaberius.mcmembership.api.model.Title;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs {@link MCMembershipCentral} against a local HTTP stub of the central server's
 * {@code /api/mcmembership} routes.
 */
class MCMembershipCentralTest {

    private static final String UUID = "6f1c0d3e-2a4b-4c5d-8e9f-001122334455";

    private static final Title VIP = new Title("t1", "vip", "VIP", null, Instant.EPOCH);

    /** The stub central server. */
    private HttpServer server;

    /** The status and body the stub answers with. */
    private volatile int status;
    private volatile String reply;

    /** The last request: method, path with query, and body. */
    private final AtomicReference<String> method = new AtomicReference<>();
    private final AtomicReference<String> target = new AtomicReference<>();
    private final AtomicReference<String> body = new AtomicReference<>();

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/mcmembership/", exchange -> {
            method.set(exchange.getRequestMethod());
            target.set(exchange.getRequestURI().toString());
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = reply.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
            if (bytes.length > 0) {
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(bytes);
                }
            }
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private MCMembershipCentral database() {
        return new MCMembershipCentral("http://127.0.0.1:" + server.getAddress().getPort() + "/", "t", 5);
    }

    private static String row(String type, String ended) {
        return "{\"account_type\":\"player\",\"account_uuid\":\"" + UUID + "\",\"title_id\":\"t1\",\"type\":\"" + type
                + "\",\"ended_time\":" + (ended == null ? "null" : "\"" + ended + "\"")
                + ",\"updated_at\":\"2026-10-27T00:00:00.000Z\"}";
    }

    @Test
    @DisplayName("Saves a membership with its end time and maps the answer")
    void saves() {
        status = 200;
        reply = "{\"membership\":" + row("vip", "2026-12-01T00:00:00.000Z") + "}";

        Membership saved = database().addOrUpdateMembership("player", UUID, VIP, Instant.parse("2026-12-01T00:00:00Z"), "Alex").join();

        assertEquals("PUT", method.get());
        assertEquals("/api/mcmembership/memberships", target.get());
        JsonObject sent = JsonParser.parseString(body.get()).getAsJsonObject();
        assertEquals("2026-12-01T00:00:00Z", sent.get("ended_time").getAsString());
        assertEquals("Alex", sent.get("given_by").getAsString());
        assertEquals(Instant.parse("2026-12-01T00:00:00Z"), saved.endedTime());
        assertEquals("vip", saved.type());
    }

    @Test
    @DisplayName("A permanent membership sends a null end time")
    void permanentSendsNull() {
        status = 200;
        reply = "{\"membership\":" + row("vip", null) + "}";

        Membership saved = database().addOrUpdateMembership("player", UUID, VIP, null, null).join();

        assertTrue(JsonParser.parseString(body.get()).getAsJsonObject().get("ended_time").isJsonNull());
        assertNull(saved.endedTime());
    }

    @Test
    @DisplayName("Find maps a 404 to empty, and lists every row")
    void findAndList() {
        status = 404;
        reply = "{\"error\":{\"code\":\"membership_not_found\",\"message\":\"No such membership.\"}}";
        assertEquals(Optional.empty(), database().getMembership("player", UUID, "vip").join());
        assertTrue(target.get().startsWith("/api/mcmembership/memberships/find?account_type=player&account_uuid=" + UUID));

        status = 200;
        reply = "{\"memberships\":[" + row("mvp", null) + "," + row("vip", "2026-12-01T00:00:00.000Z") + "]}";
        List<Membership> all = database().getActiveMemberships("player", UUID).join();
        assertEquals(2, all.size());
        assertEquals("mvp", all.get(0).type());
    }

    @Test
    @DisplayName("The history and the counts are read, each part of the filter only when it is given")
    void history() {
        status = 200;
        String key = "{\"account_type\":\"player\",\"account_uuid\":\"" + UUID + "\",\"title_id\":\"t1\",\"title\":\"vip\",";
        reply = "{\"receipts\":[" + key + "\"received_at\":\"1970-01-01T00:00:00.000Z\",\"ends_at\":null,\"ended_at\":null,"
                + "\"end_reason\":null,\"given_by\":\"Alex\"}]}";
        assertEquals(List.of(new MembershipReceipt("player", UUID, "t1", "vip", Instant.EPOCH, null, null, null, "Alex")),
                database().getReceipts(new ReceiptFilter("player", UUID, "t1", 5)).join());
        assertEquals("/api/mcmembership/memberships/history?limit=5&account_type=player&account_uuid=" + UUID
                + "&title_id=t1", target.get());

        reply = "{\"counts\":[" + key + "\"times\":3,\"first_at\":\"1970-01-01T00:00:00.000Z\","
                + "\"last_at\":\"1970-01-01T00:00:00.000Z\"}]}";
        assertEquals(List.of(new ReceiptCount("player", UUID, "t1", "vip", 3, Instant.EPOCH, Instant.EPOCH)),
                database().countReceipts(new ReceiptFilter(null, null, null, 7)).join());
        assertEquals("/api/mcmembership/memberships/counts?limit=7", target.get());
    }

    @Test
    @DisplayName("Titles are read, and a taken name answers false")
    void titles() {
        status = 200;
        reply = "{\"titles\":[{\"id\":\"t1\",\"name\":\"vip\",\"display_name\":\"VIP\",\"texture\":null,"
                + "\"created_at\":\"1970-01-01T00:00:00.000Z\"}]}";
        assertEquals(List.of(VIP), database().getTitles().join());

        status = 409;
        reply = "{\"error\":{\"code\":\"title_name_taken\"}}";
        assertFalse(database().createTitle(VIP).join());
        assertEquals("/api/mcmembership/titles", target.get());
        assertFalse(database().updateTitle(VIP, VIP).join());
        assertEquals("/api/mcmembership/titles/t1", target.get());
    }

    @Test
    @DisplayName("Archive posts the key and a refused request fails")
    void archiveAndRefusal() {
        status = 200;
        reply = "{\"archived\":true}";
        database().revokeMembership("player", UUID, VIP).join();
        assertEquals("POST", method.get());
        assertEquals("/api/mcmembership/memberships/archive", target.get());

        status = 401;
        reply = "{\"error\":{\"code\":\"unauthorized\"}}";
        assertThrows(CompletionException.class, () -> database().getActiveMemberships("player", UUID).join());
    }
}
