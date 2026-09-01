/**
 * The account a membership is keyed to, and how a player maps onto one.
 * <p>
 * {@link io.github.mcnaberius.api.account.MembershipAccountSource} carries both
 * halves of the key — the account type and the account UUID — so the rest of the
 * plugin never has to know whether memberships are bound to MCIdentity
 * identities or to player accounts on this server.
 * </p>
 */
package io.github.mcnaberius.api.account;
