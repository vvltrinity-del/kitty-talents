package com.kittytalents.loader.common.util;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** A value made the first time it is asked for, which its owner can take back. */
public final class LazyOptional<T> {
    private static final LazyOptional<?> EMPTY = new LazyOptional<>(null);

    private Supplier<? extends T> supplier;
    private T value;

    private LazyOptional(Supplier<? extends T> supplier) { this.supplier = supplier; }

    public static <T> LazyOptional<T> of(Supplier<? extends T> supplier) { return supplier == null ? empty() : new LazyOptional<>(supplier); }

    @SuppressWarnings("unchecked")
    public static <T> LazyOptional<T> empty() { return (LazyOptional<T>) EMPTY; }

    @SuppressWarnings("unchecked")
    public <X> LazyOptional<X> cast() { return (LazyOptional<X>) this; }

    private T value() {
        if (value == null && supplier != null) value = supplier.get();
        return value;
    }

    public boolean isPresent() { return supplier != null; }
    public Optional<T> resolve() { return Optional.ofNullable(value()); }
    public void ifPresent(Consumer<? super T> use) { resolve().ifPresent(use); }
    public <U> Optional<U> map(Function<? super T, ? extends U> mapper) { return resolve().map(mapper); }
    public T orElse(T other) { return resolve().orElse(other); }

    public void invalidate() {
        if (this == EMPTY) return;
        supplier = null;
        value = null;
    }
}
