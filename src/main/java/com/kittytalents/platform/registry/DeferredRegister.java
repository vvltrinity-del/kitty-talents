package com.kittytalents.platform.registry;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * The mod's registry entries: collected by the static fields of the registry classes, and written during NeoForge's
 * {@link RegisterEvent} for their registry.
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

    /** Writes the entries when NeoForge opens this registry for them. */
    public void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        modBus.addListener(RegisterEvent.class, event -> {
            if (event.getRegistryKey() != (ResourceKey<?>) registryKey) return;
            event.register(registryKey, helper -> {
                for (Entry<T, ?> e : entries) registerEntry(helper, e);
            });
        });
    }

    private static <T, I extends T> void registerEntry(RegisterEvent.RegisterHelper<T> helper, Entry<T, I> e) {
        I value = e.factory().get();
        helper.register(e.holder().getId(), value);
        e.holder().set(value);
    }

    public List<RegistryObject<? extends T>> getEntries() {
        List<RegistryObject<? extends T>> list = new ArrayList<>();
        for (Entry<T, ?> e : entries) list.add(e.holder());
        return list;
    }
}
