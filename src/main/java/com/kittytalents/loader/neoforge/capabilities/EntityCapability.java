package com.kittytalents.loader.neoforge.capabilities;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/** Something an entity offers. Fabric has no shared lookup for this, so only the mod's own code reads it. */
public final class EntityCapability<T> {
    private final Map<EntityType<?>, Function<Entity, T>> providers = new HashMap<>();

    EntityCapability() {}

    @SuppressWarnings("unchecked")
    <E extends Entity> void register(EntityType<E> type, Function<? super E, ? extends T> provider) {
        providers.put(type, (Function<Entity, T>) (Function<?, ?>) provider);
    }

    @Nullable
    public static <T> T find(Entity entity, EntityCapability<T> capability) {
        var provider = capability.providers.get(entity.getType());
        return provider == null ? null : provider.apply(entity);
    }
}
