package io.github.mcnaberius.bukkit.identity;

import io.github.mcnaberius.api.identity.IdentityBindingListener;
import io.github.mcnaberius.api.identity.IdentitySource;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Binds the pure {@link IdentitySource} contract to the live MCIdentity plugin.
 * <p>
 * MCIdentity exposes the active identity through a provider singleton and
 * publishes equip/unequip transitions as Bukkit events. This bridge reads that
 * one lookup and forwards those two events; it never touches MCIdentity's
 * database, config, or item formats.
 * </p>
 * <p>
 * Everything is resolved reflectively through the core plugin's own classloader.
 * Bukkit's {@code softdepend} declaration guarantees MCIdentity is loaded first
 * <em>when it is installed</em> and makes its classes reachable, and resolving
 * at runtime keeps this jar from having to be recompiled against every core
 * release — the same reason the universal engine detects its server platform by
 * reflection rather than compiling against three server APIs.
 * </p>
 * <p>
 * MCIdentity is optional. A server without it never reaches this class at all:
 * the plugin binds memberships to player accounts instead. This bridge exists
 * only for the servers that do have it, and every failure path still degrades to
 * an empty result, so a broken integration falls back rather than throwing on
 * the server thread.
 * </p>
 * <p>
 * The bridge owns the provider lookup; the two events are {@link MCIdentityEvents},
 * and the once-only failure warning is {@link LookupFailureLog}.
 * </p>
 */
public final class MCIdentityBridge implements IdentitySource {

    /**
     * The name MCIdentity registers under, used to find the loaded plugin.
     */
    public static final String CORE_PLUGIN_NAME = "MCIdentity";

    /**
     * The core plugin class holding the provider singleton.
     */
    private static final String PROVIDER_CLASS = "io.github.mcoriax.mcidentity.common.MCIdentityProvider";

    private final Plugin plugin;

    /**
     * Static {@code hasDatabase()} guard on the provider.
     */
    private final Method hasDatabase;

    /**
     * Static {@code instance} field holding the provider singleton.
     */
    private final Field providerInstance;

    /**
     * {@code getActiveIdentity(UUID)} on the provider singleton.
     */
    private final Method getActiveIdentity;

    /**
     * The equip and unequip events, resolved alongside the provider.
     */
    private final MCIdentityEvents events;

    /**
     * Reports the first lookup or dispatch failure and nothing after it.
     */
    private final LookupFailureLog failures;

    private MCIdentityBridge(Plugin plugin, Method hasDatabase, Field providerInstance,
                             Method getActiveIdentity, MCIdentityEvents events) {
        this.plugin = plugin;
        this.hasDatabase = hasDatabase;
        this.providerInstance = providerInstance;
        this.getActiveIdentity = getActiveIdentity;
        this.events = events;
        this.failures = new LookupFailureLog(plugin.getLogger());
    }

    /**
     * Resolves the bridge against the loaded MCIdentity plugin.
     * <p>
     * Called once at enable time; the resolved handles are cached for the
     * lifetime of the plugin.
     * </p>
     *
     * @param plugin     this plugin, used for its logger and event registration
     * @param corePlugin the loaded MCIdentity plugin, used for its classloader,
     *                   or {@code null} when MCIdentity is not installed
     * @return the bound bridge, or empty when the core plugin is missing or does
     *         not expose the expected surface
     */
    public static Optional<MCIdentityBridge> resolve(Plugin plugin, Plugin corePlugin) {
        if (corePlugin == null) {
            // Not an error: MCIdentity is optional, and the caller reports which
            // binding it settled on. Logging here would claim a problem where
            // there is only a server that does not run MCIdentity.
            return Optional.empty();
        }
        try {
            ClassLoader loader = corePlugin.getClass().getClassLoader();

            Class<?> providerClass = Class.forName(PROVIDER_CLASS, false, loader);
            Method hasDatabase = providerClass.getMethod("hasDatabase");
            Field instance = providerClass.getField("instance");
            Method getActiveIdentity = providerClass.getMethod("getActiveIdentity", UUID.class);

            return Optional.of(new MCIdentityBridge(
                    plugin, hasDatabase, instance, getActiveIdentity, MCIdentityEvents.resolve(loader)));
        } catch (ReflectiveOperationException | RuntimeException e) {
            plugin.getLogger().severe("Could not bind to " + CORE_PLUGIN_NAME + " ("
                    + e.getClass().getSimpleName() + ": " + e.getMessage()
                    + "). The installed " + CORE_PLUGIN_NAME + " version may be incompatible; "
                    + "memberships fall back to player accounts.");
            return Optional.empty();
        }
    }

    @Override
    public boolean isReady() {
        try {
            return Boolean.TRUE.equals(hasDatabase.invoke(null));
        } catch (ReflectiveOperationException | RuntimeException e) {
            failures.report(e);
            return false;
        }
    }

    @Override
    public CompletableFuture<Optional<UUID>> activeIdentity(UUID playerUuid) {
        if (playerUuid == null) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        try {
            Object provider = providerInstance.get(null);
            if (provider == null) {
                return CompletableFuture.completedFuture(Optional.empty());
            }
            Object result = getActiveIdentity.invoke(provider, playerUuid);
            if (!(result instanceof CompletableFuture<?> future)) {
                return CompletableFuture.completedFuture(Optional.empty());
            }
            // The core answers with CompletableFuture<Optional<UUID>>; both the
            // future's payload and its contents are JDK types, so the values are
            // re-checked here rather than trusted through an unchecked cast.
            return future.thenApply(value -> value instanceof Optional<?> optional
                    && optional.orElse(null) instanceof UUID identityUuid
                    ? Optional.of(identityUuid)
                    : Optional.<UUID>empty());
        } catch (ReflectiveOperationException | RuntimeException e) {
            failures.report(e);
            return CompletableFuture.completedFuture(Optional.empty());
        }
    }

    /**
     * Subscribes a listener to the identity equip and unequip transitions.
     * Both run at {@code MONITOR} priority and skip cancelled events, so the
     * listener observes only transitions that actually took effect.
     *
     * @param listener the listener notified on each transition
     */
    public void subscribe(IdentityBindingListener listener) {
        events.subscribe(plugin, listener, failures);
    }
}
