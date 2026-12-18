package com.kittytalents.platform.registry;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.util.Objects;
import java.util.function.Supplier;

/** A registered value (Forge's RegistryObject): filled in when its {@link DeferredRegister} registers. */
public final class RegistryObject<T> implements Supplier<T> {
    private final ResourceKey<T> key;
    private T value;

    RegistryObject(ResourceKey<T> key) {
        this.key = key;
    }

    void set(T value) {
        this.value = value;
    }

    @Override
    public T get() {
        return Objects.requireNonNull(value, () -> "Registry entry not registered yet: " + key.identifier());
    }

    public boolean isPresent() {
        return value != null;
    }

    public Identifier getId() {
        return key.identifier();
    }

    public ResourceKey<T> getKey() {
        return key;
    }

    @SuppressWarnings("unchecked")
    public static <T> ResourceKey<Registry<T>> castKey(ResourceKey<? extends Registry<?>> key) {
        return (ResourceKey<Registry<T>>) key;
    }
}
