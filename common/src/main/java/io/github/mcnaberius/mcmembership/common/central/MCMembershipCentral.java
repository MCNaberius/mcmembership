package io.github.mcnaberius.mcmembership.common.central;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import io.github.mcnaberius.api.database.IMembershipDatabase;
import io.github.mcnaberius.api.model.Membership;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static io.github.mcnaberius.mcmembership.common.central.CentralHttpClient.expectSuccess;
import static io.github.mcnaberius.mcmembership.common.central.CentralHttpClient.object;
import static io.github.mcnaberius.mcmembership.common.central.CentralMembershipJson.enc;
import static io.github.mcnaberius.mcmembership.common.central.CentralMembershipJson.key;
import static io.github.mcnaberius.mcmembership.common.central.CentralMembershipJson.parse;
import static io.github.mcnaberius.mcmembership.common.central.CentralMembershipJson.query;

/**
 * Central-server backed {@link IMembershipDatabase}, used when {@code database.type} is
 * {@code central}.
 *
 * <p>Every membership lives on one central server ({@code MCEngine/server-expressjs}) under
 * {@code /api/mcmembership}, so every game server on the network sees the same memberships
 * without holding database credentials. Each request carries {@code central_server.token} as a
 * Bearer token and gives up after {@code central_server.timeout_seconds}. The server owns its
 * schema, so {@link #initialize()} has nothing to do.</p>
 *
 * <p>This class maps the contract onto routes; the transport is {@link CentralHttpClient} and
 * the wire shape is {@link CentralMembershipJson}.</p>
 */
public class MCMembershipCentral implements IMembershipDatabase {

    /**
     * The transport every route goes through.
     */
    private final CentralHttpClient http;

    /**
     * Constructs the backend.
     *
     * @param baseUrl        The base URL of the central server (a trailing slash is stripped).
     * @param apiToken       The Bearer token matching the server's {@code SERVER_API_TOKEN}.
     * @param timeoutSeconds How long one request may take; zero or less falls back to 120 seconds.
     */
    public MCMembershipCentral(String baseUrl, String apiToken, int timeoutSeconds) {
        this.http = new CentralHttpClient(baseUrl, apiToken, timeoutSeconds);
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Void> initialize() {
        // The central server creates and migrates its own tables.
        return CompletableFuture.completedFuture(null);
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Void> close() {
        return CompletableFuture.completedFuture(null);
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Membership> addOrUpdateMembership(String accountType, String accountUuid, String type, Instant endedTime) {
        JsonObject body = key(accountType, accountUuid);
        body.addProperty("type", type);
        if (endedTime == null) {
            body.add("ended_time", JsonNull.INSTANCE);
        } else {
            body.addProperty("ended_time", endedTime.toString());
        }
        return http.send("PUT", "/memberships", body).thenApply(response -> {
            expectSuccess(response, "save");
            return parse(object(response).getAsJsonObject("membership"));
        });
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Optional<Membership>> getMembership(String accountType, String accountUuid, String type) {
        return http.send("GET", "/memberships/find?" + query(accountType, accountUuid) + "&type=" + enc(type), null)
                .thenApply(response -> {
                    if (response.statusCode() == 404) {
                        return Optional.empty();
                    }
                    expectSuccess(response, "read");
                    return Optional.of(parse(object(response).getAsJsonObject("membership")));
                });
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<List<Membership>> getActiveMemberships(String accountType, String accountUuid) {
        return http.send("GET", "/memberships?" + query(accountType, accountUuid), null).thenApply(response -> {
            expectSuccess(response, "list");
            List<Membership> memberships = new ArrayList<>();
            JsonElement rows = object(response).get("memberships");
            if (rows != null && rows.isJsonArray()) {
                for (JsonElement row : rows.getAsJsonArray()) {
                    if (row.isJsonObject()) {
                        memberships.add(parse(row.getAsJsonObject()));
                    }
                }
            }
            return memberships;
        });
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Void> archiveMembership(String accountType, String accountUuid, String type) {
        JsonObject body = key(accountType, accountUuid);
        body.addProperty("type", type);
        return http.send("POST", "/memberships/archive", body).thenAccept(response -> expectSuccess(response, "archive"));
    }
}
