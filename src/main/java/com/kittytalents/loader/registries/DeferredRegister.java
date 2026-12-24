package com.kittytalents.loader.registries;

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
    private record Entry<T, I extends T>(RegistryObject<I> holder, Supplier<? extends I> factory) {
        void addTo(Registry<T> registry) {
            I value = factory.get();
            Registry.register(registry, holder.getId(), value);
            holder.set(value);
        }
    }

    private final ResourceLocation registry;
    private final String modId;
    private final List<Entry<T, ?>> entries = new ArrayList<>();
    private final List<RegistryObject<T>> holders = new ArrayList<>();
    private boolean registered;

    private DeferredRegister(ResourceLocation registry, String modId) {
        this.registry = registry;
        this.modId = modId;
    }

    public static <T> DeferredRegister<T> create(ForgeRegistries.Reg<T> registry, String modId) {
        return new DeferredRegister<>(registry.vanilla().key().location(), modId);
    }

    public static <T> DeferredRegister<T> create(ResourceKey<? extends Registry<T>> registry, String modId) {
        return new DeferredRegister<>(registry.location(), modId);
    }

    @SuppressWarnings("unchecked")
    public <I extends T> RegistryObject<I> register(String name, Supplier<? extends I> factory) {
        if (registered) throw new IllegalStateException("Too late to add " + name + " to " + registry);
        RegistryObject<I> holder = new RegistryObject<>(new ResourceLocation(modId, name));
        entries.add(new Entry<>(holder, factory));
        holders.add((RegistryObject<T>) holder);
        return holder;
    }

    /** Called once, by the Fabric entry point. */
    @SuppressWarnings("unchecked")
    public void register() {
        if (registered) return;
        registered = true;
        Registry<T> target = (Registry<T>) BuiltInRegistries.REGISTRY.get(registry);
        if (target == null) throw new IllegalStateException("Unknown registry " + registry);
        for (Entry<T, ?> e : entries) e.addTo(target);
    }

    public Collection<RegistryObject<T>> getEntries() { return Collections.unmodifiableList(holders); }
}
