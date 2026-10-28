package io.github.mcnaberius.mcmembership.common.central;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * The HTTP transport to the central server's {@code /api/mcmembership} routes:
 * the base URL, the Bearer token, the per-request timeout, and the JSON
 * encoding of request and response bodies. It knows nothing about memberships.
 */
final class CentralHttpClient {

    /**
     * The route prefix every membership request is issued under.
     */
    private static final String API_PREFIX = "/api/mcmembership";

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
     * @param baseUrl        The base URL of the central server (a trailing slash is stripped).
     * @param apiToken       The Bearer token matching the server's {@code SERVER_API_TOKEN}.
     * @param timeoutSeconds How long one request may take; zero or less falls back to 120 seconds.
     */
    CentralHttpClient(String baseUrl, String apiToken, int timeoutSeconds) {
        String url = baseUrl == null ? "" : baseUrl.trim();
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        this.baseUrl = url;
        this.apiToken = apiToken == null ? "" : apiToken;
        this.timeout = Duration.ofSeconds(timeoutSeconds > 0 ? timeoutSeconds : 120);
        this.httpClient = HttpClient.newBuilder().connectTimeout(this.timeout).build();
    }

    /**
     * Issues one request under {@code /api/mcmembership}.
     *
     * @param method The HTTP method.
     * @param path   The path and query below {@code /api/mcmembership}.
     * @param body   The JSON body, or {@code null} for none.
     * @return The response.
     */
    CompletableFuture<HttpResponse<String>> send(String method, String path, JsonObject body) {
        HttpRequest request;
        try {
            request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + API_PREFIX + path))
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
    static void expectSuccess(HttpResponse<String> response, String action) {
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
    static JsonObject object(HttpResponse<String> response) {
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }
}
