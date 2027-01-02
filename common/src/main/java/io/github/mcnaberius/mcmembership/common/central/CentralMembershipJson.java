package io.github.mcnaberius.mcmembership.common.central;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.MembershipReceipt;
import io.github.mcnaberius.mcmembership.api.model.ReceiptCount;
import io.github.mcnaberius.mcmembership.api.model.ReceiptFilter;
import io.github.mcnaberius.mcmembership.api.model.Title;
import io.github.mcnaberius.mcmembership.api.model.Title;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.CompletionException;

/**
 * The central server's wire shape for memberships: the snake_case JSON object
 * it sends back, and the account key as a request body or a query string.
 */
final class CentralMembershipJson {

    private CentralMembershipJson() {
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
                string(json, "title_id"),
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
    static JsonObject key(String accountType, String accountUuid) {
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
    static String query(String accountType, String accountUuid) {
        return "account_type=" + enc(accountType) + "&account_uuid=" + enc(accountUuid);
    }

    /**
     * Builds a filter as a query string.
     *
     * @param filter The filter.
     * @return The query, without a leading {@code ?}.
     */
    static String query(ReceiptFilter filter) {
        return "limit=" + filter.limit()
                + (filter.accountUuid() == null ? "" : "&" + query(filter.accountType(), filter.accountUuid()))
                + (filter.titleId() == null ? "" : "&title_id=" + enc(filter.titleId()));
    }

    /**
     * Reads one time an account got a title.
     *
     * @param object The row.
     * @return The time.
     */
    static MembershipReceipt receipt(JsonObject object) {
        return new MembershipReceipt(string(object, "account_type"), string(object, "account_uuid"),
                string(object, "title_id"), string(object, "title"), instant(object, "received_at"),
                instant(object, "ends_at"), instant(object, "ended_at"), textOrNull(object, "end_reason"),
                textOrNull(object, "given_by"));
    }

    /**
     * Reads how many times an account got a title.
     *
     * @param object The row.
     * @return The count.
     */
    static ReceiptCount count(JsonObject object) {
        return new ReceiptCount(string(object, "account_type"), string(object, "account_uuid"),
                string(object, "title_id"), string(object, "title"), object.get("times").getAsLong(),
                instant(object, "first_at"), instant(object, "last_at"));
    }

    private static String textOrNull(JsonObject object, String key) {
        String value = string(object, key);
        return value.isEmpty() ? null : value;
    }

    /**
     * URL-encodes a query value.
     *
     * @param value The raw value.
     * @return The encoded value.
     */
    static String enc(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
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
     * @return The instant, or {@code null} when absent or null.
     * @throws java.time.format.DateTimeParseException When it is not an instant: null would turn a timed membership
     *                                                 into a permanent one.
     */
    private static Instant instant(JsonObject object, String key) {
        JsonElement value = object.get(key);
        if (value == null || value.isJsonNull()) {
            return null;
        }
        return Instant.parse(value.getAsString());
    }

    /**
     * Reads a title.
     *
     * @param object The row.
     * @return The title.
     */
    static Title title(JsonObject object) {
        String texture = string(object, "texture");
        return new Title(string(object, "id"), string(object, "name"), string(object, "display_name"),
                texture.isEmpty() ? null : texture, instant(object, "created_at"));
    }

    /**
     * The fields of a title that can change.
     *
     * @param title The title.
     * @return The body; a missing texture is sent as null.
     */
    static JsonObject body(Title title) {
        JsonObject body = new JsonObject();
        body.addProperty("name", title.name());
        body.addProperty("display_name", title.displayName());
        body.addProperty("texture", title.texture());
        return body;
    }
}
