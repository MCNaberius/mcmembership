package io.github.mcnaberius.common.database.mongodb;

import com.mongodb.client.*;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import io.github.mcnaberius.api.database.IMembershipDatabase;
import io.github.mcnaberius.api.model.Membership;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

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

    public MCMembershipMongoDB(String connectionString, String databaseName) {
        this.mongoClient = MongoClients.create(connectionString);
        this.database = mongoClient.getDatabase(databaseName);
        this.membershipsCollection = database.getCollection("memberships");
        this.archivedCollection = database.getCollection("archived_memberships");
        this.accountsCollection = database.getCollection("accounts");
        initialize();
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            // MongoDB creates collections on demand, but we can ensure indexes
            membershipsCollection.createIndex(new Document("account_type", 1).append("account_uuid", 1).append("type", 1));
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
    public CompletableFuture<Membership> addOrUpdateMembership(String accountType, String accountUuid, String type, Instant endedTime) {
        return CompletableFuture.supplyAsync(() -> {
            Bson filter = Filters.and(
                    Filters.eq("account_type", accountType),
                    Filters.eq("account_uuid", accountUuid),
                    Filters.eq("type", type)
            );

            Document doc = new Document("account_type", accountType)
                    .append("account_uuid", accountUuid)
                    .append("type", type)
                    .append("ended_time", endedTime != null ? Date.from(endedTime) : null)
                    .append("updated_at", Date.from(Instant.now()));

            ensureAccount(accountType, accountUuid);
            membershipsCollection.replaceOne(filter, doc, new ReplaceOptions().upsert(true));
            return getMembership(accountType, accountUuid, type).join().orElseThrow();
        });
    }

    @Override
    public CompletableFuture<Optional<Membership>> getMembership(String accountType, String accountUuid, String type) {
        return CompletableFuture.supplyAsync(() -> {
            Bson filter = Filters.and(
                    Filters.eq("account_type", accountType),
                    Filters.eq("account_uuid", accountUuid),
                    Filters.eq("type", type)
            );

            Document doc = membershipsCollection.find(filter).first();
            if (doc != null) {
                Date ended = doc.getDate("ended_time");
                Date updated = doc.getDate("updated_at");
                return Optional.of(new Membership(
                        doc.getString("account_type"),
                        doc.getString("account_uuid"),
                        doc.getString("type"),
                        ended != null ? ended.toInstant() : null,
                        updated != null ? updated.toInstant() : Instant.now()
                ));
            }
            return Optional.empty();
        });
    }

    @Override
    public CompletableFuture<List<Membership>> getActiveMemberships(String accountType, String accountUuid) {
        return CompletableFuture.supplyAsync(() -> {
            List<Membership> memberships = new ArrayList<>();
            Bson filter = Filters.and(
                    Filters.eq("account_type", accountType),
                    Filters.eq("account_uuid", accountUuid)
            );

            for (Document doc : membershipsCollection.find(filter)) {
                Date ended = doc.getDate("ended_time");
                Date updated = doc.getDate("updated_at");
                memberships.add(new Membership(
                        doc.getString("account_type"),
                        doc.getString("account_uuid"),
                        doc.getString("type"),
                        ended != null ? ended.toInstant() : null,
                        updated != null ? updated.toInstant() : Instant.now()
                ));
            }
            return memberships;
        });
    }

    @Override
    public CompletableFuture<Void> archiveMembership(String accountType, String accountUuid, String type) {
        return CompletableFuture.runAsync(() -> {
            Bson filter = Filters.and(
                    Filters.eq("account_type", accountType),
                    Filters.eq("account_uuid", accountUuid),
                    Filters.eq("type", type)
            );

            Document doc = membershipsCollection.find(filter).first();
            if (doc != null) {
                doc.append("archived_at", Date.from(Instant.now()));
                archivedCollection.insertOne(doc);
                membershipsCollection.deleteOne(filter);
            }
        });
    }

    /**
     * Registers an account in the shared {@code accounts} collection when it is
     * missing, with the same fields as the SQL backends' {@code accounts} table.
     */
    private void ensureAccount(String accountType, String accountUuid) {
        Date now = Date.from(Instant.now());
        accountsCollection.updateOne(
                Filters.and(Filters.eq("account_type", accountType), Filters.eq("account_uuid", accountUuid)),
                Updates.combine(
                        Updates.setOnInsert("account_type", accountType),
                        Updates.setOnInsert("account_uuid", accountUuid),
                        Updates.setOnInsert("created_at", now),
                        Updates.setOnInsert("updated_at", now)),
                new UpdateOptions().upsert(true));
    }
}
