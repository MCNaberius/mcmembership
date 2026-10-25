/**
 * Read-only MCAgents AI tools that let a player ask about their own memberships.
 * <p>
 * This module is pure Java. Each tool implements the local
 * {@link io.github.mcnaberius.tools.PluginTool} mirror of the MCAgents
 * {@code AITool} contract and reads membership data through
 * {@link io.github.mcnaberius.tools.MembershipToolPort}, which the bukkit layer
 * implements. {@link io.github.mcnaberius.tools.MCAgentsToolAdapter} exposes a
 * tool to MCAgents through a reflective proxy, so no MCAgents artifact is on the
 * compile classpath and MCAgents stays optional.
 * </p>
 */
package io.github.mcnaberius.tools;
