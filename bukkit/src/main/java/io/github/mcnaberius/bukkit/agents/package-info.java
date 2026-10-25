/**
 * Runtime binding to the MCAgents plugin. The membership AI tools are handed to
 * MCAgents reflectively through its own classloader, so no MCAgents artifact is
 * on the compile classpath and MCAgents stays optional.
 * {@link io.github.mcnaberius.bukkit.agents.MCAgentsGlobal} reads MCAgents' own
 * {@code agents.model} and {@code agents.token} the same way, for the
 * {@code global} values of the {@code agents} block.
 */
package io.github.mcnaberius.bukkit.agents;
