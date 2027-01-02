package io.github.mcnaberius.mcmembership.common.central;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.mcengine.mclibs.common.central.CentralHttpClient;
import io.github.mcengine.mclibs.common.central.CentralServerException;
import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.MembershipReceipt;
import io.github.mcnaberius.mcmembership.api.model.ReceiptCount;
import io.github.mcnaberius.mcmembership.api.model.ReceiptFilter;
import io.github.mcnaberius.mcmembership.api.model.Title;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

import static io.github.mcnaberius.mcmembership.common.central.CentralMembershipJson.body;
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

    private static final String TITLES = "/api/mcmembership/titles";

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
    public CompletableFuture<Membership> addOrUpdateMembership(String accountType, String accountUuid, Title title,
                                                               Instant endedTime, String givenBy) {
        JsonObject body = key(accountType, accountUuid);
        body.addProperty("title_id", title.id());
        // The server requires ended_time to be present: a permanent membership sends null.
        body.add("ended_time", JsonNull.INSTANCE);
        if (endedTime != null) {
            body.addProperty("ended_time", endedTime.toString());
        }
        if (givenBy != null) {
            body.addProperty("given_by", givenBy);
        }
        return call("PUT", MEMBERSHIPS, body).thenApply(reply -> parse(reply.getAsJsonObject("membership")));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Optional<Membership>> getMembership(String accountType, String accountUuid, String titleId) {
        return this.http.read(MEMBERSHIPS + "/find?" + query(accountType, accountUuid) + "&title_id=" + enc(titleId),
                Optional.empty(),
                reply -> Optional.of(parse(reply.getAsJsonObject().getAsJsonObject("membership"))));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<List<Membership>> getActiveMemberships(String accountType, String accountUuid) {
        return call("GET", MEMBERSHIPS + "?" + query(accountType, accountUuid), null)
                .thenApply(reply -> rows(reply, "memberships", CentralMembershipJson::parse));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Boolean> revokeMembership(String accountType, String accountUuid, Title title) {
        JsonObject body = key(accountType, accountUuid);
        body.addProperty("title_id", title.id());
        return call("POST", MEMBERSHIPS + "/archive", body).thenApply(reply -> reply.get("archived").getAsBoolean());
    }

    /** {@inheritDoc} The server ends them by its own clock. */
    @Override
    public CompletableFuture<List<Membership>> expireMemberships(Instant now) {
        return call("POST", MEMBERSHIPS + "/expire", new JsonObject())
                .thenApply(reply -> rows(reply, "memberships", CentralMembershipJson::parse));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<List<Title>> getTitles() {
        return call("GET", TITLES, null).thenApply(reply -> rows(reply, "titles", CentralMembershipJson::title));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Boolean> createTitle(Title title) {
        JsonObject body = body(title);
        body.addProperty("id", title.id());
        body.addProperty("created_at", title.createdAt().toString());
        return written("POST", TITLES, body);
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Boolean> updateTitle(Title before, Title after) {
        return written("PUT", TITLES + "/" + enc(after.id()), body(after));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Boolean> deleteTitle(Title title) {
        JsonObject body = new JsonObject();
        body.addProperty("id", title.id());
        return call("POST", TITLES + "/delete", body).thenApply(reply -> reply.get("deleted").getAsBoolean());
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<List<Membership>> getHolders(Title title, int limit) {
        return call("GET", TITLES + "/holders?id=" + enc(title.id()) + "&limit=" + limit, null)
                .thenApply(reply -> rows(reply, "memberships", CentralMembershipJson::parse));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<List<MembershipReceipt>> getReceipts(ReceiptFilter filter) {
        return call("GET", MEMBERSHIPS + "/history?" + query(filter), null)
                .thenApply(reply -> rows(reply, "receipts", CentralMembershipJson::receipt));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<List<ReceiptCount>> countReceipts(ReceiptFilter filter) {
        return call("GET", MEMBERSHIPS + "/counts?" + query(filter), null)
                .thenApply(reply -> rows(reply, "counts", CentralMembershipJson::count));
    }

    /** False for a taken name (409) and for a title that is gone (404). */
    private CompletableFuture<Boolean> written(String method, String path, JsonObject body) {
        return this.http.send(method, path, body).thenApply(response -> {
            int status = response.statusCode();
            if (status == 409 || status == 404) {
                return false;
            }
            if (status / 100 != 2) {
                throw new CentralServerException(method, path, status);
            }
            return true;
        });
    }

    private static <T> List<T> rows(JsonObject reply, String name, Function<JsonObject, T> parser) {
        List<T> rows = new ArrayList<>();
        for (JsonElement row : reply.getAsJsonArray(name)) {
            rows.add(parser.apply(row.getAsJsonObject()));
        }
        return rows;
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
