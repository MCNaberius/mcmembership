/**
 * The plumbing the SQL membership backends share: the pooled connection, the
 * shared {@code accounts} table and the membership tables that reference it,
 * the queries every dialect runs the same way, and the archive transaction.
 * Each dialect keeps its own upsert.
 */
package io.github.mcnaberius.mcmembership.common.database.jdbc;
