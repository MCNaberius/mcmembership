package io.github.mcnaberius.bukkit.identity;

import io.github.mcnaberius.api.identity.IdentityBindingListener;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import java.lang.reflect.Method;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * MCIdentity's equip and unequip events, resolved reflectively, and the
 * forwarding of each to an {@link IdentityBindingListener}.
 * <p>
 * The event classes are only known reflectively, so the handlers are
 * registered as dynamic executors instead of {@code @EventHandler} methods.
 * </p>
 */
final class MCIdentityEvents {

    /**
     * Event published when a player equips an identity.
     */
    static final String EQUIP_EVENT_CLASS = "io.github.mcoriax.mcidentity.bukkit.event.MCIdentityEquipEvent";

    /**
     * Event published when a player unequips an identity.
     */
    static final String UNEQUIP_EVENT_CLASS = "io.github.mcoriax.mcidentity.bukkit.event.MCIdentityUnequipEvent";

    /**
     * Accessor both identity events expose, carrying the identity UUID.
     */
    private static final String IDENTITY_UUID_METHOD = "getIdentityUuid";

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

    private MCIdentityEvents(Class<? extends Event> equipEvent, Class<? extends Event> unequipEvent,
                             Method equipIdentityUuid, Method unequipIdentityUuid) {
        this.equipEvent = equipEvent;
        this.unequipEvent = unequipEvent;
        this.equipIdentityUuid = equipIdentityUuid;
        this.unequipIdentityUuid = unequipIdentityUuid;
    }

    /**
     * Resolves both event classes and their accessor through the core plugin's
     * classloader.
     *
     * @param loader the MCIdentity plugin's classloader
     * @return the resolved events
     * @throws ReflectiveOperationException when a class or accessor is missing
     */
    static MCIdentityEvents resolve(ClassLoader loader) throws ReflectiveOperationException {
        Class<? extends Event> equipEvent =
                Class.forName(EQUIP_EVENT_CLASS, false, loader).asSubclass(Event.class);
        Class<? extends Event> unequipEvent =
                Class.forName(UNEQUIP_EVENT_CLASS, false, loader).asSubclass(Event.class);
        return new MCIdentityEvents(equipEvent, unequipEvent,
                equipEvent.getMethod(IDENTITY_UUID_METHOD),
                unequipEvent.getMethod(IDENTITY_UUID_METHOD));
    }

    /**
     * Subscribes a listener to the identity equip and unequip transitions.
     * Both run at {@link EventPriority#MONITOR} and skip cancelled events, so
     * the listener observes only transitions that actually took effect.
     *
     * @param plugin   the plugin the executors are registered for
     * @param listener the listener notified on each transition
     * @param failures where a broken accessor is reported
     */
    void subscribe(Plugin plugin, IdentityBindingListener listener, LookupFailureLog failures) {
        PluginManager plugins = plugin.getServer().getPluginManager();
        // Bukkit keys registrations by listener instance; this marker carries no
        // handler methods of its own since the executors below do the dispatch.
        Listener marker = new Listener() {
        };

        plugins.registerEvent(equipEvent, marker, EventPriority.MONITOR,
                (ignored, event) -> dispatch(event, equipEvent, equipIdentityUuid,
                        listener::onIdentityEquipped, failures),
                plugin, true);

        plugins.registerEvent(unequipEvent, marker, EventPriority.MONITOR,
                (ignored, event) -> dispatch(event, unequipEvent, unequipIdentityUuid,
                        listener::onIdentityUnequipped, failures),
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
     * @param failures     where a broken accessor is reported
     */
    private static void dispatch(Event event, Class<? extends Event> expectedType,
                                 Method accessor, Consumer<UUID> callback, LookupFailureLog failures) {
        if (!expectedType.isInstance(event)) {
            return;
        }
        try {
            if (accessor.invoke(event) instanceof UUID identityUuid) {
                callback.accept(identityUuid);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            failures.report(e);
        }
    }
}
