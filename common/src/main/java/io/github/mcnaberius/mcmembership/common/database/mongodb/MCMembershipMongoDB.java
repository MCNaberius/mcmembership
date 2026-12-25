package io.github.mcnaberius.mcmembership.common.database.mongodb;

import com.mongodb.client.*;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase;
import io.github.mcnaberius.mcmembership.api.model.Membership;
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
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            // MongoDB creates collections on demand, but we can ensure indexes
            membershipsCollection.createIndex(new Document("account_type", 1).append("account_uuid", 1).append("type", 1),
                    new IndexOptions().unique(true));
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
            Bson filter = filter(accountType, accountUuid, type);
            Document doc = new Document("account_type", accountType)
                    .append("account_uuid", accountUuid)
                    .append("type", type)
                    .append("ended_time", endedTime != null ? Date.from(endedTime) : null)
                    .append("updated_at", Date.from(Instant.now()));

            ensureAccount(accountType, accountUuid);
            MongoUpsert.run(() -> membershipsCollection.replaceOne(filter, doc, new ReplaceOptions().upsert(true)));
            return getMembership(accountType, accountUuid, type).join().orElseThrow();
        });
    }

    @Override
    public CompletableFuture<Optional<Membership>> getMembership(String accountType, String accountUuid, String type) {
        return CompletableFuture.supplyAsync(() -> {
            Bson filter = filter(accountType, accountUuid, type);
            return Optional.ofNullable(membershipsCollection.find(filter).first()).map(MCMembershipMongoDB::read);
        });
    }

    @Override
    public CompletableFuture<List<Membership>> getActiveMemberships(String accountType, String accountUuid) {
        return CompletableFuture.supplyAsync(() -> {
            List<Membership> memberships = new ArrayList<>();
            for (Document doc : membershipsCollection.find(filter(accountType, accountUuid))) {
                memberships.add(read(doc));
            }
            return memberships;
        });
    }

    @Override
    public CompletableFuture<Void> archiveMembership(String accountType, String accountUuid, String type) {
        return CompletableFuture.runAsync(() -> {
            Bson filter = filter(accountType, accountUuid, type);
            Document doc = membershipsCollection.find(filter).first();
            if (doc != null) {
                doc.append("archived_at", Date.from(Instant.now()));
                // An upsert, so a revoke that failed after this line can run again.
                archivedCollection.replaceOne(Filters.eq("_id", doc.get("_id")), doc, new ReplaceOptions().upsert(true));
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

    private static Bson filter(String accountType, String accountUuid, String type) {
        return Filters.and(filter(accountType, accountUuid), Filters.eq("type", type));
    }

    private static Membership read(Document doc) {
        Date ended = doc.getDate("ended_time");
        Date updated = doc.getDate("updated_at");
        return new Membership(
                doc.getString("account_type"),
                doc.getString("account_uuid"),
                doc.getString("type"),
                ended != null ? ended.toInstant() : null,
                updated != null ? updated.toInstant() : Instant.now());
    }
}
