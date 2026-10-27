package io.github.mcnaberius.mcmembership.common.central;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.mcnaberius.api.database.IMembershipDatabase;
import io.github.mcnaberius.api.model.Membership;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * Central-server backed {@link IMembershipDatabase}, used when {@code database.type} is
 * {@code central}.
 *
 * <p>Every membership lives on one central server ({@code MCEngine/server-expressjs}) under
 * {@code /api/mcmembership}, so every game server on the network sees the same memberships
 * without holding database credentials. Each request carries {@code central_server.token} as a
 * Bearer token and gives up after {@code central_server.timeout_seconds}. The server owns its
 * schema, so {@link #initialize()} has nothing to do.</p>
 */
public class MCMembershipCentral implements IMembershipDatabase {

    /**
     * The base URL of the central server, without a trailing slash.
     */
    private final String baseUrl;

    /**
     * The Bearer token matching the central server's {@code SERVER_API_TOKEN}.
     */
    private final String apiToken;

    /**
     * How long one request may take.
     */
    private final Duration timeout;

    /**
     * The HTTP client used to issue requests.
     */
    private final HttpClient httpClient;

    /**
     * JSON serializer. Nulls are kept: a permanent membership is sent as
     * {@code "ended_time": null}, which the server requires to be present.
     */
    private final Gson gson = new GsonBuilder().serializeNulls().create();

    /**
     * Constructs the backend.
     *
     * @param baseUrl        The base URL of the central server (a trailing slash is stripped).
     * @param apiToken       The Bearer token matching the server's {@code SERVER_API_TOKEN}.
     * @param timeoutSeconds How long one request may take; zero or less falls back to 120 seconds.
     */
    public MCMembershipCentral(String baseUrl, String apiToken, int timeoutSeconds) {
        String url = baseUrl == null ? "" : baseUrl.trim();
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        this.baseUrl = url;
        this.apiToken = apiToken == null ? "" : apiToken;
        this.timeout = Duration.ofSeconds(timeoutSeconds > 0 ? timeoutSeconds : 120);
        this.httpClient = HttpClient.newBuilder().connectTimeout(this.timeout).build();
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
        return send("PUT", "/memberships", body).thenApply(response -> {
            expectSuccess(response, "save");
            return parse(object(response).getAsJsonObject("membership"));
        });
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Optional<Membership>> getMembership(String accountType, String accountUuid, String type) {
        return send("GET", "/memberships/find?" + query(accountType, accountUuid) + "&type=" + enc(type), null)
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
        return send("GET", "/memberships?" + query(accountType, accountUuid), null).thenApply(response -> {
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
        return send("POST", "/memberships/archive", body).thenAccept(response -> expectSuccess(response, "archive"));
    }

    /**
     * Maps one membership from the server's snake_case shape.
     *
     * @param json The membership object.
     * @return The membership.
     */
    static Membership parse(JsonObject json) {
        if (json == null) {
            throw new CompletionException(new IllegalStateException("The central server sent no membership."));
        }
        Instant updated = instant(json, "updated_at");
        return new Membership(
                string(json, "account_type"),
                string(json, "account_uuid"),
                string(json, "type"),
                instant(json, "ended_time"),
                updated != null ? updated : Instant.now());
    }

    /**
     * Builds the account key every request body carries.
     *
     * @param accountType The account type.
     * @param accountUuid The account UUID.
     * @return The body with the key set.
     */
    private static JsonObject key(String accountType, String accountUuid) {
        JsonObject body = new JsonObject();
        body.addProperty("account_type", accountType);
        body.addProperty("account_uuid", accountUuid);
        return body;
    }

    /**
     * Builds the account key as a query string.
     *
     * @param accountType The account type.
     * @param accountUuid The account UUID.
     * @return The query, without a leading {@code ?}.
     */
    private static String query(String accountType, String accountUuid) {
        return "account_type=" + enc(accountType) + "&account_uuid=" + enc(accountUuid);
    }

    /**
     * URL-encodes a query value.
     *
     * @param value The raw value.
     * @return The encoded value.
     */
    private static String enc(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    /**
     * Issues one request under {@code /api/mcmembership}.
     *
     * @param method The HTTP method.
     * @param path   The path and query below {@code /api/mcmembership}.
     * @param body   The JSON body, or {@code null} for none.
     * @return The response.
     */
    private CompletableFuture<HttpResponse<String>> send(String method, String path, JsonObject body) {
        HttpRequest request;
        try {
            request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/mcmembership" + path))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiToken)
                    .method(method, body == null
                            ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(gson.toJson(body), StandardCharsets.UTF_8))
                    .build();
        } catch (IllegalArgumentException e) {
            return CompletableFuture.failedFuture(new IllegalStateException("central_server.url is not a valid URL: " + e.getMessage(), e));
        }
        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString());
    }

    /**
     * Fails when the central server refused a request.
     *
     * @param response The response.
     * @param action   What was attempted, for the message.
     */
    private static void expectSuccess(HttpResponse<String> response, String action) {
        if (response.statusCode() >= 400) {
            throw new CompletionException(new IllegalStateException(
                    "Central server refused to " + action + " memberships: HTTP " + response.statusCode() + " " + response.body()));
        }
    }

    /**
     * Parses a response body as a JSON object.
     *
     * @param response The response.
     * @return The object.
     */
    private static JsonObject object(HttpResponse<String> response) {
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }

    /**
     * Reads a string member, empty when it is absent or null.
     *
     * @param object The object.
     * @param key    The member name.
     * @return The value.
     */
    private static String string(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }

    /**
     * Reads an ISO-8601 instant member.
     *
     * @param object The object.
     * @param key    The member name.
     * @return The instant, or {@code null} when absent, null, or unparseable.
     */
    private static Instant instant(JsonObject object, String key) {
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonPrimitive()) {
            return null;
        }
        try {
            return Instant.parse(value.getAsString());
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
