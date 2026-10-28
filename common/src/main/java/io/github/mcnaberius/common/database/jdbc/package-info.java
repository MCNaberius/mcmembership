/**
 * The plumbing the SQL membership backends share: the pooled connection, the
 * queries every dialect runs the same way, and the archive transaction. Each
 * dialect keeps its own schema and upsert.
 */
package io.github.mcnaberius.common.database.jdbc;
