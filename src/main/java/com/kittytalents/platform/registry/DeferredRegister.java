package com.kittytalents.platform.registry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Forge's DeferredRegister on Fabric: entries are collected by the static fields of the registry classes and written
 * to the vanilla registry when {@link #register()} runs during mod initialization.
 */
public final class DeferredRegister<T> {
    private final ResourceKey<? extends Registry<T>> registryKey;
    private final String modId;
    private final List<Entry<T, ?>> entries = new ArrayList<>();
    private boolean registered;

    private record Entry<T, I extends T>(RegistryObject<I> holder, Supplier<? extends I> factory) {}

    private DeferredRegister(ResourceKey<? extends Registry<T>> registryKey, String modId) {
        this.registryKey = registryKey;
        this.modId = modId;
    }

    public static <T> DeferredRegister<T> create(ResourceKey<? extends Registry<T>> registryKey, String modId) {
        return new DeferredRegister<>(registryKey, modId);
    }

    /** The id this register gives {@code name}, for Item/Block properties' setId (needed before construction in 26.x). */
    @SuppressWarnings("unchecked")
    public <I extends T> ResourceKey<I> key(String name) {
        return (ResourceKey<I>) ResourceKey.create(registryKey, Identifier.fromNamespaceAndPath(modId, name));
    }

    @SuppressWarnings("unchecked")
    public <I extends T> RegistryObject<I> register(String name, Supplier<? extends I> factory) {
        if (registered) throw new IllegalStateException("Too late to add " + name + " to " + registryKey.identifier());
        RegistryObject<I> holder = new RegistryObject<>((ResourceKey<I>) (ResourceKey<?>) key(name));
        entries.add(new Entry<>(holder, factory));
        return holder;
    }

    /** Writes every entry into the vanilla registry. Call once, from mod initialization. */
    @SuppressWarnings("unchecked")
    public void register() {
        if (registered) return;
        registered = true;
        Registry<T> registry = (Registry<T>) BuiltInRegistries.REGISTRY.getValue(registryKey.identifier());
        if (registry == null) throw new IllegalStateException("Unknown registry " + registryKey.identifier());
        for (Entry<T, ?> e : entries) registerEntry(registry, e);
    }

    private static <T, I extends T> void registerEntry(Registry<T> registry, Entry<T, I> e) {
        I value = e.factory().get();
        Registry.register(registry, e.holder().getId(), value);
        e.holder().set(value);
    }

    /** Forge took the mod event bus here; on Fabric registration is immediate. */
    public void register(Object ignoredBus) {
        register();
    }

    public List<RegistryObject<? extends T>> getEntries() {
        List<RegistryObject<? extends T>> list = new ArrayList<>();
        for (Entry<T, ?> e : entries) list.add(e.holder());
        return list;
    }
}
