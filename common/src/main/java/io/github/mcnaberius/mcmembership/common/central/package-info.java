/**
 * The client side of the central server ({@code MCEngine/server-expressjs}).
 *
 * <p>{@link io.github.mcnaberius.mcmembership.common.central.MCMembershipCentral} is the
 * {@code database.type: central} backend: it implements
 * {@link io.github.mcnaberius.mcmembership.api.database.IMembershipDatabase} against the server's
 * {@code /api/mcmembership} routes, using the shared top-level {@code central_server} block. The
 * package follows the {@code io.github.{org}.{repo}.common.central} name every plugin on the
 * network uses for its central client.</p>
 */
package io.github.mcnaberius.mcmembership.common.central;
