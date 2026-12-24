package com.kittytalents.loader.eventbus;

import com.kittytalents.loader.eventbus.api.Event;
import com.kittytalents.loader.eventbus.api.EventPriority;
import com.kittytalents.loader.eventbus.api.IEventBus;
import com.kittytalents.loader.eventbus.api.SubscribeEvent;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * The small event bus the mod's handlers run on, with Forge's rules: highest priority first, then in the order they
 * registered; a listener for a base event class also gets its subclasses.
 */
public final class EventBus implements IEventBus {
    private record Listener(Object owner, Class<?> type, EventPriority priority, boolean receiveCanceled, Consumer<Event> call) {}

    private static final Listener[] NONE = new Listener[0];

    private final List<Listener> all = new ArrayList<>();
    private final Map<Class<?>, Listener[]> byEvent = new ConcurrentHashMap<>();

    @Override
    public synchronized void register(Object target) {
        boolean isClass = target instanceof Class<?>;
        Class<?> type = isClass ? (Class<?>) target : target.getClass();
        int found = 0;
        for (Method m : type.getMethods()) {
            SubscribeEvent s = m.getAnnotation(SubscribeEvent.class);
            if (s == null || Modifier.isStatic(m.getModifiers()) != isClass) continue;
            if (m.getParameterCount() != 1 || !Event.class.isAssignableFrom(m.getParameterTypes()[0])) {
                throw new IllegalArgumentException(m + " is not an event handler");
            }
            all.add(new Listener(target, m.getParameterTypes()[0], s.priority(), s.receiveCanceled(), caller(m, isClass ? null : target)));
            found++;
        }
        if (found == 0) throw new IllegalArgumentException(type + " has no @SubscribeEvent methods");
        byEvent.clear();
    }

    private static Consumer<Event> caller(Method m, Object instance) {
        try {
            MethodHandle h = MethodHandles.publicLookup().unreflect(m);
            if (instance != null) h = h.bindTo(instance);
            MethodHandle call = h.asType(MethodType.methodType(void.class, Event.class));
            return e -> {
                try {
                    call.invokeExact(e);
                } catch (RuntimeException | Error t) {
                    throw t;
                } catch (Throwable t) {
                    throw new RuntimeException(t);
                }
            };
        } catch (IllegalAccessException e) {
            throw new IllegalArgumentException(m + " must be public, in a public class", e);
        }
    }

    @Override
    public synchronized void unregister(Object target) {
        all.removeIf(l -> l.owner == target);
        byEvent.clear();
    }

    @Override
    @SuppressWarnings("unchecked")
    public synchronized <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Class<T> type, Consumer<T> listener) {
        all.add(new Listener(listener, type, priority, receiveCanceled, (Consumer<Event>) (Consumer<?>) listener));
        byEvent.clear();
    }

    private synchronized Listener[] resolve(Class<?> event) {
        Listener[] found = all.stream().filter(l -> l.type.isAssignableFrom(event))
                .sorted(Comparator.comparing(Listener::priority)).toArray(Listener[]::new);
        if (found.length == 0) found = NONE;
        byEvent.put(event, found);
        return found;
    }

    @Override
    public boolean post(Event event) { return fire(event).isCanceled(); }

    @Override
    public <T extends Event> T fire(T event) {
        Listener[] listeners = byEvent.get(event.getClass());
        if (listeners == null) listeners = resolve(event.getClass());
        for (Listener l : listeners) {
            if (!l.receiveCanceled && event.isCanceled()) continue;
            l.call.accept(event);
        }
        return event;
    }

    /** Whether anything listens to this event type, so callers can skip building one. */
    public boolean hasListeners(Class<? extends Event> event) {
        Listener[] listeners = byEvent.get(event);
        return (listeners == null ? resolve(event) : listeners).length > 0;
    }
}
