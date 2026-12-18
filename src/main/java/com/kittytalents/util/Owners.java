package com.kittytalents.util;

import net.minecraft.world.entity.OwnableEntity;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/** Owner UUIDs of tamed animals (26.x stores an EntityReference; 1.20.1 had OwnableEntity#getOwnerUUID). */
public final class Owners {
    private Owners() {}

    public static @Nullable UUID uuid(@Nullable Object entity) {
        if (entity instanceof OwnableEntity ownable) {
            var ref = ownable.getOwnerReference();
            return ref == null ? null : ref.getUUID();
        }
        return null;
    }
}
