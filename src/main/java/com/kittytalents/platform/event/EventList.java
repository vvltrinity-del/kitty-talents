package com.kittytalents.platform.event;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Listeners for one event type, run highest priority first. A listener that returns true cancels the event and the
 * rest are skipped (the Forge 66 convention the handlers were written for).
 */
public final class EventList<E> {
    public static final int HIGHEST = 2, HIGH = 1, NORMAL = 0, LOW = -1, LOWEST = -2;

    private record Listener<E>(int priority, Predicate<E> handler) {}

    private final List<Listener<E>> listeners = new ArrayList<>();
    private volatile Listener<E>[] baked = newArray(0);

    @SuppressWarnings("unchecked")
    private static <E> Listener<E>[] newArray(int n) {
        return (Listener<E>[]) new Listener[n];
    }

    public synchronized void addListener(Consumer<E> handler) {
        add(NORMAL, e -> { handler.accept(e); return false; });
    }

    public synchronized void addListener(int priority, Consumer<E> handler) {
        add(priority, e -> { handler.accept(e); return false; });
    }

    public synchronized void addCancellable(Predicate<E> handler) {
        add(NORMAL, handler);
    }

    public synchronized void addCancellable(int priority, Predicate<E> handler) {
        add(priority, handler);
    }

    private void add(int priority, Predicate<E> handler) {
        listeners.add(new Listener<>(priority, handler));
        listeners.sort(Comparator.comparingInt((Listener<E> l) -> l.priority).reversed());
        baked = listeners.toArray(newArray(0));
    }

    /** Runs the listeners; true when one cancelled the event. */
    public boolean post(E event) {
        for (Listener<E> l : baked) {
            if (l.handler.test(event)) return true;
        }
        return false;
    }

    public boolean hasListeners() {
        return baked.length > 0;
    }
}
