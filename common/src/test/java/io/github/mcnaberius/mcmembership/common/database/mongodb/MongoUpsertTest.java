package io.github.mcnaberius.mcmembership.common.database.mongodb;

import com.mongodb.MongoWriteException;
import com.mongodb.ServerAddress;
import com.mongodb.WriteError;
import org.bson.BsonDocument;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MongoUpsertTest {

    private static final int DUPLICATE_KEY = 11000;

    @Test
    void anUpsertThatLostTheRaceRunsAgain() {
        AtomicInteger runs = new AtomicInteger();
        MongoUpsert.run(() -> {
            if (runs.incrementAndGet() == 1) {
                throw failure(DUPLICATE_KEY);
            }
        });
        assertEquals(2, runs.get());
    }

    @Test
    void anotherFailureIsReported() {
        assertThrows(MongoWriteException.class, () -> MongoUpsert.run(() -> {
            throw failure(121);
        }));
    }

    private static MongoWriteException failure(int code) {
        return new MongoWriteException(new WriteError(code, "refused", new BsonDocument()), new ServerAddress(), Set.of());
    }
}
