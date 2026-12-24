package io.github.mcnaberius.mcmembership.common.database.mongodb;

import com.mongodb.ErrorCategory;
import com.mongodb.MongoWriteException;

/**
 * Runs an upsert again when another one inserted the same key first. The second run then updates that document.
 */
final class MongoUpsert {

    private MongoUpsert() {
    }

    /**
     * @param upsert the write
     */
    static void run(Runnable upsert) {
        try {
            upsert.run();
        } catch (MongoWriteException e) {
            if (e.getError().getCategory() != ErrorCategory.DUPLICATE_KEY) {
                throw e;
            }
            upsert.run();
        }
    }
}
