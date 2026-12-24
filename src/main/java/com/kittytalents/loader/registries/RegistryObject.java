package com.kittytalents.loader.registries;

import net.minecraft.resources.ResourceLocation;

import java.util.Objects;
import java.util.function.Supplier;

/** A registered value: filled in when its {@link DeferredRegister} registers. */
public final class RegistryObject<T> implements Supplier<T> {
    private final ResourceLocation id;
    private T value;

    RegistryObject(ResourceLocation id) { this.id = id; }

    void set(T value) { this.value = value; }

    @Override
    public T get() { return Objects.requireNonNull(value, () -> "Not registered yet: " + id); }

    public boolean isPresent() { return value != null; }
    public ResourceLocation getId() { return id; }
}
