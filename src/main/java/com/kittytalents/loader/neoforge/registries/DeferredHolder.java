package com.kittytalents.loader.neoforge.registries;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.Objects;
import java.util.function.Supplier;

/** A registered value: filled in when its {@link DeferredRegister} registers. */
public final class DeferredHolder<R, T extends R> implements Supplier<T> {
    private final ResourceKey<R> key;
    private T value;

    DeferredHolder(ResourceKey<R> key) { this.key = key; }

    void set(T value) { this.value = value; }

    @Override
    public T get() {
        return Objects.requireNonNull(value, () -> "Not registered yet: " + key.location());
    }

    public T value() { return get(); }

    public boolean isBound() { return value != null; }

    public ResourceLocation getId() { return key.location(); }

    public ResourceKey<R> getKey() { return key; }
}
