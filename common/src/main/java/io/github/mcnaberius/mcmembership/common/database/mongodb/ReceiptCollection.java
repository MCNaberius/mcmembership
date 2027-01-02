package io.github.mcnaberius.mcmembership.common.database.mongodb;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Accumulators;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import io.github.mcnaberius.mcmembership.api.model.MembershipReceipt;
import io.github.mcnaberius.mcmembership.api.model.ReceiptCount;
import io.github.mcnaberius.mcmembership.api.model.ReceiptFilter;
import io.github.mcnaberius.mcmembership.api.model.Title;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The {@code membership_history} collection: one document for each time an account got a title. */
final class ReceiptCollection {

    private final MongoCollection<Document> history;

    ReceiptCollection(MongoCollection<Document> history) {
        this.history = history;
    }

    void createIndexes() {
        history.createIndex(new Document("account_uuid", 1).append("title_id", 1));
        history.createIndex(new Document("title_id", 1));
    }

    /** Writes that the account got the title. What it held of it before, as {@code key} finds it, ends here. */
    void add(Bson key, Document membership, Title title, String givenBy) {
        Date now = Date.from(Instant.now());
        end(key, "replaced", now);
        history.insertOne(new Document("_id", UUID.randomUUID().toString())
                .append("account_type", membership.getString("account_type"))
                .append("account_uuid", membership.getString("account_uuid"))
                .append("title_id", title.id())
                .append("title_name", title.name())
                .append("received_at", now)
                .append("ends_at", membership.getDate("ended_time"))
                .append("ended_at", null)
                .append("end_reason", null)
                .append("given_by", givenBy));
    }

    /** Ends what {@code key} finds: {@code expired} at its own end when that has passed, else {@code reason} now. */
    void end(Bson key, String reason, Date now) {
        Bson open = Filters.and(key, Filters.eq("ended_at", null));
        // A pipeline, because the end is copied from another field.
        history.updateMany(Filters.and(open, Filters.lte("ends_at", now)),
                List.of(new Document("$set", new Document("ended_at", "$ends_at").append("end_reason", "expired"))));
        history.updateMany(open, Updates.combine(Updates.set("ended_at", now), Updates.set("end_reason", reason)));
    }

    /** @param names the name of each title by id */
    List<MembershipReceipt> receipts(ReceiptFilter filter, Map<String, String> names) {
        List<MembershipReceipt> receipts = new ArrayList<>();
        for (Document doc : history.find(matching(filter)).sort(Sorts.descending("received_at")).limit(filter.limit())) {
            receipts.add(new MembershipReceipt(doc.getString("account_type"), doc.getString("account_uuid"),
                    doc.getString("title_id"), names.getOrDefault(doc.getString("title_id"), doc.getString("title_name")),
                    instant(doc, "received_at"), instant(doc, "ends_at"), instant(doc, "ended_at"),
                    doc.getString("end_reason"), doc.getString("given_by")));
        }
        return receipts;
    }

    /** @param names the name of each title by id */
    List<ReceiptCount> counts(ReceiptFilter filter, Map<String, String> names) {
        Document group = new Document("account_type", "$account_type").append("account_uuid", "$account_uuid")
                .append("title_id", "$title_id");
        List<ReceiptCount> counts = new ArrayList<>();
        for (Document row : history.aggregate(List.of(Aggregates.match(matching(filter)),
                Aggregates.group(group, Accumulators.sum("times", 1L), Accumulators.max("title_name", "$title_name"),
                        Accumulators.min("first_at", "$received_at"), Accumulators.max("last_at", "$received_at")),
                Aggregates.sort(Sorts.descending("times", "last_at")), Aggregates.limit(filter.limit())))) {
            Document key = row.get("_id", Document.class);
            counts.add(new ReceiptCount(key.getString("account_type"), key.getString("account_uuid"),
                    key.getString("title_id"), names.getOrDefault(key.getString("title_id"), row.getString("title_name")),
                    row.getLong("times"), instant(row, "first_at"), instant(row, "last_at")));
        }
        return counts;
    }

    private static Bson matching(ReceiptFilter filter) {
        Document query = new Document();
        if (filter.accountUuid() != null) {
            query.append("account_type", filter.accountType()).append("account_uuid", filter.accountUuid());
        }
        if (filter.titleId() != null) {
            query.append("title_id", filter.titleId());
        }
        return query;
    }

    private static Instant instant(Document doc, String field) {
        Date time = doc.getDate(field);
        return time == null ? null : time.toInstant();
    }
}
