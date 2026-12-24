package com.kittytalents.loader.eventbus.api;

import java.util.function.Consumer;

public interface IEventBus {
    /** Registers the {@link SubscribeEvent} methods of an object, or the static ones of a class. */
    void register(Object target);

    /** Removes a target given to {@link #register} or a listener given to {@link #addListener}. */
    void unregister(Object target);

    <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Class<T> type, Consumer<T> listener);

    default <T extends Event> void addListener(Class<T> type, Consumer<T> listener) {
        addListener(EventPriority.NORMAL, false, type, listener);
    }

    /** Runs the listeners; true when one of them canceled the event. */
    boolean post(Event event);

    /** Runs the listeners and returns the event. */
    <T extends Event> T fire(T event);
}
