/**
 * Platform-agnostic scheduling abstraction. Shared bukkit code schedules work
 * through {@link io.github.mcnaberius.bukkit.scheduler.Schedulers}, and each
 * platform installs the appropriate {@link io.github.mcnaberius.bukkit.scheduler.PlatformScheduler}
 * (classic Bukkit scheduler on Spigot/Paper, region-aware scheduler on Folia).
 */
package io.github.mcnaberius.bukkit.scheduler;
