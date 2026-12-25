package io.github.mcnaberius.mcmembership.common.central;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.mcengine.mclibs.common.central.CentralHttpClient;
import io.github.mcengine.mclibs.common.central.CentralServerException;
import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.api.model.Membership;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static io.github.mcnaberius.mcmembership.common.central.CentralMembershipJson.enc;
import static io.github.mcnaberius.mcmembership.common.central.CentralMembershipJson.key;
import static io.github.mcnaberius.mcmembership.common.central.CentralMembershipJson.parse;
import static io.github.mcnaberius.mcmembership.common.central.CentralMembershipJson.query;

/**
 * Central-server backed {@link IMembershipDatabase}, used when {@code database.type} is
 * {@code central}.
 *
 * <p>Every membership lives on one central server ({@code MCEngine/server-axum}) under
 * {@code /api/mcmembership}, so every game server on the network sees the same memberships
 * without holding database credentials. The server owns its schema, so {@link #initialize()}
 * has nothing to do.</p>
 */
public class MCMembershipCentral implements IMembershipDatabase {

    private static final String MEMBERSHIPS = "/api/mcmembership/memberships";

    private final CentralHttpClient http;

    /**
     * Constructs the backend.
     *
     * @param baseUrl        The base URL of the central server (a trailing slash is stripped).
     * @param apiToken       An issued key of the central server, or its master key.
     * @param timeoutSeconds How long one request may take; zero or less falls back to 120 seconds.
     * @throws IllegalArgumentException When the URL is not https, except http to this machine.
     */
    public MCMembershipCentral(String baseUrl, String apiToken, int timeoutSeconds) {
        this.http = new CentralHttpClient(baseUrl, apiToken, Duration.ofSeconds(timeoutSeconds > 0 ? timeoutSeconds : 120));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.completedFuture(null);
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Void> close() {
        return CompletableFuture.runAsync(this.http::close);
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Membership> addOrUpdateMembership(String accountType, String accountUuid, String type, Instant endedTime) {
        JsonObject body = key(accountType, accountUuid);
        body.addProperty("type", type);
        // The server requires ended_time to be present: a permanent membership sends null.
        body.add("ended_time", JsonNull.INSTANCE);
        if (endedTime != null) {
            body.addProperty("ended_time", endedTime.toString());
        }
        return call("PUT", MEMBERSHIPS, body).thenApply(reply -> parse(reply.getAsJsonObject("membership")));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Optional<Membership>> getMembership(String accountType, String accountUuid, String type) {
        return this.http.read(MEMBERSHIPS + "/find?" + query(accountType, accountUuid) + "&type=" + enc(type),
                Optional.empty(),
                reply -> Optional.of(parse(reply.getAsJsonObject().getAsJsonObject("membership"))));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<List<Membership>> getActiveMemberships(String accountType, String accountUuid) {
        return call("GET", MEMBERSHIPS + "?" + query(accountType, accountUuid), null).thenApply(reply -> {
            List<Membership> memberships = new ArrayList<>();
            JsonElement rows = reply.get("memberships");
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
        return this.http.write("POST", MEMBERSHIPS + "/archive", body);
    }

    /**
     * Issues a request whose reply is a JSON object, and fails on anything but a 2xx answer,
     * a 404 included.
     */
    private CompletableFuture<JsonObject> call(String method, String path, JsonObject body) {
        return this.http.send(method, path, body).thenApply(response -> {
            if (response.statusCode() / 100 != 2) {
                throw new CentralServerException(method, path, response.statusCode());
            }
            return JsonParser.parseString(response.body()).getAsJsonObject();
        });
    }
}
