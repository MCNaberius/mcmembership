package io.github.mcnaberius.mcmembership.common.database.mongodb;

import com.mongodb.ErrorCategory;
import com.mongodb.MongoWriteException;
import com.mongodb.client.*;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.api.model.Membership;
import io.github.mcnaberius.mcmembership.api.model.Title;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;

/**
 * MongoDB Database implementation for MCMembership.
 */
public class MCMembershipMongoDB implements IMembershipDatabase {

    private final MongoClient mongoClient;
    private final MongoDatabase database;
    private final MongoCollection<Document> membershipsCollection;
    private final MongoCollection<Document> archivedCollection;
    /** The shared collection every account is registered in, as the SQL backends' accounts table. */
    private final MongoCollection<Document> accountsCollection;

    private final MongoCollection<Document> titlesCollection;

    public MCMembershipMongoDB(String connectionString, String databaseName) {
        this.mongoClient = MongoClients.create(connectionString);
        this.database = mongoClient.getDatabase(databaseName);
        this.membershipsCollection = database.getCollection("memberships");
        this.archivedCollection = database.getCollection("archived_memberships");
        this.accountsCollection = database.getCollection("accounts");
        this.titlesCollection = database.getCollection("membership_titles");
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            // MongoDB creates collections on demand, but we can ensure indexes
            membershipsCollection.createIndex(new Document("account_type", 1).append("account_uuid", 1).append("title_id", 1),
                    new IndexOptions().unique(true));
            membershipsCollection.createIndex(new Document("title_id", 1));
            titlesCollection.createIndex(new Document("name", 1), new IndexOptions().unique(true));
            membershipsCollection.createIndex(new Document("account_uuid", 1));
            accountsCollection.createIndex(new Document("account_type", 1).append("account_uuid", 1),
                    new IndexOptions().unique(true));
        });
    }

    @Override
    public CompletableFuture<Void> close() {
        return CompletableFuture.runAsync(mongoClient::close);
    }

    @Override
    public CompletableFuture<Membership> addOrUpdateMembership(String accountType, String accountUuid, Title title,
                                                               Instant endedTime) {
        return CompletableFuture.supplyAsync(() -> {
            Bson filter = filter(accountType, accountUuid, title.id());
            Document doc = new Document("account_type", accountType)
                    .append("account_uuid", accountUuid)
                    .append("title_id", title.id())
                    .append("ended_time", endedTime != null ? Date.from(endedTime) : null)
                    .append("updated_at", Date.from(Instant.now()));

            ensureAccount(accountType, accountUuid);
            MongoUpsert.run(() -> membershipsCollection.replaceOne(filter, doc, new ReplaceOptions().upsert(true)));
            return named(List.of(doc)).get(0);
        });
    }

    @Override
    public CompletableFuture<Optional<Membership>> getMembership(String accountType, String accountUuid, String titleId) {
        return CompletableFuture.supplyAsync(() ->
                named(membershipsCollection.find(filter(accountType, accountUuid, titleId))).stream().findFirst());
    }

    @Override
    public CompletableFuture<List<Membership>> getActiveMemberships(String accountType, String accountUuid) {
        return CompletableFuture.supplyAsync(() ->
                named(membershipsCollection.find(filter(accountType, accountUuid))));
    }

    @Override
    public CompletableFuture<List<Membership>> getHolders(Title title, int limit) {
        return CompletableFuture.supplyAsync(() ->
                named(membershipsCollection.find(held(title, Instant.now())).limit(limit)));
    }

    @Override
    public CompletableFuture<Boolean> archiveMembership(String accountType, String accountUuid, Title title) {
        return CompletableFuture.supplyAsync(() -> {
            Bson filter = filter(accountType, accountUuid, title.id());
            Document doc = membershipsCollection.find(filter).first();
            return doc != null && archive(doc, filter);
        });
    }

    @Override
    public CompletableFuture<List<Membership>> expireMemberships(Instant now) {
        return CompletableFuture.supplyAsync(() -> {
            List<Document> archived = new ArrayList<>();
            Bson ended = Filters.lte("ended_time", Date.from(now));
            for (Document doc : membershipsCollection.find(ended).limit(500)) {
                // A membership renewed or taken by another server since the read no longer matches.
                if (archive(doc, Filters.and(Filters.eq("_id", doc.get("_id")), ended))) {
                    archived.add(doc);
                }
            }
            return named(archived);
        });
    }

    @Override
    public CompletableFuture<List<Title>> getTitles() {
        return CompletableFuture.supplyAsync(() -> {
            List<Title> titles = new ArrayList<>();
            for (Document doc : titlesCollection.find().sort(new Document("name", 1))) {
                titles.add(new Title(doc.getString("_id"), doc.getString("name"), doc.getString("display_name"),
                        doc.getString("texture"), doc.getDate("created_at").toInstant()));
            }
            return titles;
        });
    }

    @Override
    public CompletableFuture<Boolean> createTitle(Title title) {
        return CompletableFuture.supplyAsync(() -> unlessNameTaken(() -> {
            titlesCollection.insertOne(document(title));
            return true;
        }));
    }

    @Override
    public CompletableFuture<Boolean> updateTitle(Title before, Title after) {
        return CompletableFuture.supplyAsync(() -> unlessNameTaken(() ->
                titlesCollection.replaceOne(Filters.eq("_id", after.id()), document(after)).getMatchedCount() == 1));
    }

    @Override
    public CompletableFuture<Boolean> deleteTitle(Title title) {
        return CompletableFuture.supplyAsync(() -> {
            if (membershipsCollection.countDocuments(held(title, Instant.now())) > 0) {
                return false;
            }
            for (Document doc : membershipsCollection.find(Filters.eq("title_id", title.id()))) {
                archive(doc, Filters.eq("_id", doc.get("_id")));
            }
            return titlesCollection.deleteOne(Filters.eq("_id", title.id())).getDeletedCount() == 1;
        });
    }

    /** Writes the archive first, by {@code _id}, so a run that failed halfway can run again. */
    private boolean archive(Document doc, Bson filter) {
        Document archived = new Document(doc).append("archived_at", Date.from(Instant.now()));
        archivedCollection.replaceOne(Filters.eq("_id", doc.get("_id")), archived, new ReplaceOptions().upsert(true));
        return membershipsCollection.deleteOne(filter).getDeletedCount() == 1;
    }

    /** Adds the name of each title. A membership of a title that is gone is left out. */
    private List<Membership> named(Iterable<Document> documents) {
        Map<String, String> names = new HashMap<>();
        for (Document title : titlesCollection.find()) {
            names.put(title.getString("_id"), title.getString("name"));
        }
        List<Membership> memberships = new ArrayList<>();
        for (Document doc : documents) {
            String name = names.get(doc.getString("title_id"));
            if (name != null) {
                memberships.add(read(doc, name));
            }
        }
        return memberships;
    }

    private static Bson held(Title title, Instant now) {
        return Filters.and(Filters.eq("title_id", title.id()),
                Filters.or(Filters.eq("ended_time", null), Filters.gt("ended_time", Date.from(now))));
    }

    private static Document document(Title title) {
        return new Document("_id", title.id())
                .append("name", title.name())
                .append("display_name", title.displayName())
                .append("texture", title.texture())
                .append("created_at", Date.from(title.createdAt()));
    }

    private static boolean unlessNameTaken(BooleanSupplier write) {
        try {
            return write.getAsBoolean();
        } catch (MongoWriteException e) {
            if (e.getError().getCategory() != ErrorCategory.DUPLICATE_KEY) {
                throw e;
            }
            return false;
        }
    }

    /**
     * Registers an account in the shared {@code accounts} collection when it is
     * missing, with the same fields as the SQL backends' {@code accounts} table.
     */
    private void ensureAccount(String accountType, String accountUuid) {
        Date now = Date.from(Instant.now());
        MongoUpsert.run(() -> accountsCollection.updateOne(
                filter(accountType, accountUuid),
                Updates.combine(
                        Updates.setOnInsert("account_type", accountType),
                        Updates.setOnInsert("account_uuid", accountUuid),
                        Updates.setOnInsert("created_at", now),
                        Updates.setOnInsert("updated_at", now)),
                new UpdateOptions().upsert(true)));
    }

    private static Bson filter(String accountType, String accountUuid) {
        return Filters.and(Filters.eq("account_type", accountType), Filters.eq("account_uuid", accountUuid));
    }

    private static Bson filter(String accountType, String accountUuid, String titleId) {
        return Filters.and(filter(accountType, accountUuid), Filters.eq("title_id", titleId));
    }

    private static Membership read(Document doc, String name) {
        Date ended = doc.getDate("ended_time");
        Date updated = doc.getDate("updated_at");
        return new Membership(
                doc.getString("account_type"),
                doc.getString("account_uuid"),
                doc.getString("title_id"),
                name,
                ended != null ? ended.toInstant() : null,
                updated != null ? updated.toInstant() : Instant.now());
    }
}
