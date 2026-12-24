package com.kittytalents.loader.neoforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/** Collects the entries of the registry classes' static fields and writes them to the game registry in {@link #register()}. */
public final class DeferredRegister<T> {
    private record Entry<T, I extends T>(DeferredHolder<T, I> holder, Supplier<? extends I> factory) {
        void addTo(Registry<T> registry) {
            I value = factory.get();
            Registry.register(registry, holder.getId(), value);
            holder.set(value);
        }
    }

    private final ResourceKey<? extends Registry<T>> registry;
    private final String modId;
    private final List<Entry<T, ?>> entries = new ArrayList<>();
    private final List<DeferredHolder<T, ? extends T>> holders = new ArrayList<>();
    private boolean registered;

    private DeferredRegister(ResourceKey<? extends Registry<T>> registry, String modId) {
        this.registry = registry;
        this.modId = modId;
    }

    public static <T> DeferredRegister<T> create(Registry<T> registry, String modId) {
        return new DeferredRegister<>(registry.key(), modId);
    }

    public static <T> DeferredRegister<T> create(ResourceKey<? extends Registry<T>> registry, String modId) {
        return new DeferredRegister<>(registry, modId);
    }

    @SuppressWarnings("unchecked")
    public <I extends T> DeferredHolder<T, I> register(String name, Supplier<? extends I> factory) {
        if (registered) throw new IllegalStateException("Too late to add " + name + " to " + registry.location());
        DeferredHolder<T, I> holder = new DeferredHolder<>(ResourceKey.create((ResourceKey<Registry<T>>) registry,
                ResourceLocation.fromNamespaceAndPath(modId, name)));
        entries.add(new Entry<>(holder, factory));
        holders.add(holder);
        return holder;
    }

    /** Called once, by the Fabric entry point. */
    @SuppressWarnings("unchecked")
    public void register() {
        if (registered) return;
        registered = true;
        Registry<T> target = (Registry<T>) BuiltInRegistries.REGISTRY.get(registry.location());
        if (target == null) throw new IllegalStateException("Unknown registry " + registry.location());
        for (Entry<T, ?> e : entries) e.addTo(target);
    }

    public Collection<DeferredHolder<T, ? extends T>> getEntries() {
        return Collections.unmodifiableList(holders);
    }
}
