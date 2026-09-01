package io.github.mcnaberius.bukkit.identity;

import io.github.mcnaberius.api.identity.IdentityBindingListener;
import io.github.mcnaberius.api.identity.IdentitySource;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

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

    /**
     * Event published when a player equips an identity.
     */
    private static final String EQUIP_EVENT_CLASS = "io.github.mcoriax.mcidentity.bukkit.event.MCIdentityEquipEvent";

    /**
     * Event published when a player unequips an identity.
     */
    private static final String UNEQUIP_EVENT_CLASS = "io.github.mcoriax.mcidentity.bukkit.event.MCIdentityUnequipEvent";

    /**
     * Accessor both identity events expose, carrying the identity UUID.
     */
    private static final String IDENTITY_UUID_METHOD = "getIdentityUuid";

    private final Plugin plugin;

    private final Logger logger;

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
     * The two identity event classes, already narrowed to Bukkit events.
     */
    private final Class<? extends Event> equipEvent;
    private final Class<? extends Event> unequipEvent;

    /**
     * {@code getIdentityUuid()} on each of the two event classes.
     */
    private final Method equipIdentityUuid;
    private final Method unequipIdentityUuid;

    /**
     * Whether a lookup failure has already been logged, so a persistent problem
     * does not flood the console on every interaction.
     */
    private volatile boolean lookupFailureLogged;

    private MCIdentityBridge(Plugin plugin, Method hasDatabase, Field providerInstance,
                             Method getActiveIdentity, Class<? extends Event> equipEvent,
                             Class<? extends Event> unequipEvent, Method equipIdentityUuid,
                             Method unequipIdentityUuid) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.hasDatabase = hasDatabase;
        this.providerInstance = providerInstance;
        this.getActiveIdentity = getActiveIdentity;
        this.equipEvent = equipEvent;
        this.unequipEvent = unequipEvent;
        this.equipIdentityUuid = equipIdentityUuid;
        this.unequipIdentityUuid = unequipIdentityUuid;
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

            Class<? extends Event> equipEvent =
                    Class.forName(EQUIP_EVENT_CLASS, false, loader).asSubclass(Event.class);
            Class<? extends Event> unequipEvent =
                    Class.forName(UNEQUIP_EVENT_CLASS, false, loader).asSubclass(Event.class);

            return Optional.of(new MCIdentityBridge(
                    plugin, hasDatabase, instance, getActiveIdentity,
                    equipEvent, unequipEvent,
                    equipEvent.getMethod(IDENTITY_UUID_METHOD),
                    unequipEvent.getMethod(IDENTITY_UUID_METHOD)));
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
            logLookupFailureOnce(e);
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
            logLookupFailureOnce(e);
            return CompletableFuture.completedFuture(Optional.empty());
        }
    }

    /**
     * Subscribes a listener to the identity equip and unequip transitions.
     * <p>
     * The event classes are only known reflectively, so the handlers are
     * registered as dynamic executors instead of {@code @EventHandler} methods.
     * Both run at {@link EventPriority#MONITOR} and skip cancelled events, so
     * the listener observes only transitions that actually took effect.
     * </p>
     *
     * @param listener the listener notified on each transition
     */
    public void subscribe(IdentityBindingListener listener) {
        PluginManager plugins = plugin.getServer().getPluginManager();
        // Bukkit keys registrations by listener instance; this marker carries no
        // handler methods of its own since the executors below do the dispatch.
        Listener marker = new Listener() {
        };

        plugins.registerEvent(equipEvent, marker, EventPriority.MONITOR,
                (ignored, event) -> dispatch(event, equipEvent, equipIdentityUuid,
                        listener::onIdentityEquipped),
                plugin, true);

        plugins.registerEvent(unequipEvent, marker, EventPriority.MONITOR,
                (ignored, event) -> dispatch(event, unequipEvent, unequipIdentityUuid,
                        listener::onIdentityUnequipped),
                plugin, true);
    }

    /**
     * Reads the identity UUID off an event and hands it to a callback, swallowing
     * a broken integration rather than propagating it into the event bus.
     *
     * @param event        the fired event
     * @param expectedType the event class this executor was registered for
     * @param accessor     the reflective {@code getIdentityUuid()} handle
     * @param callback     the callback receiving the identity UUID
     */
    private void dispatch(Event event, Class<? extends Event> expectedType,
                          Method accessor, java.util.function.Consumer<UUID> callback) {
        if (!expectedType.isInstance(event)) {
            return;
        }
        try {
            if (accessor.invoke(event) instanceof UUID identityUuid) {
                callback.accept(identityUuid);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            logLookupFailureOnce(e);
        }
    }

    /**
     * Logs the first failure at warning level and stays quiet afterwards.
     *
     * @param error the failure to report
     */
    private void logLookupFailureOnce(Throwable error) {
        if (lookupFailureLogged) {
            return;
        }
        lookupFailureLogged = true;
        logger.log(Level.WARNING, "Failed to read identity state from " + CORE_PLUGIN_NAME
                + ". Identity memberships will not resolve until this is fixed. "
                + "This message is logged once.", error);
    }
}
