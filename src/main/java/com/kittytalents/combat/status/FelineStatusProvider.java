package com.kittytalents.combat.status;

import com.kittytalents.loader.Attachments;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;

/** The feline statuses (Bleed, Catnip Poison...) on a living entity, saved with it ({@link Attachments#FELINE_STATUS}). */
public final class FelineStatusProvider {
    private FelineStatusProvider() {}

    /** The entity's statuses, created when missing. */
    public static IFelineStatusCapability of(LivingEntity entity) {
        return entity.getAttachedOrCreate(Attachments.FELINE_STATUS);
    }

    /** The entity's statuses, or null if it never had any (so reading them adds no save data). */
    @Nullable
    public static IFelineStatusCapability existing(LivingEntity entity) {
        return entity.getAttached(Attachments.FELINE_STATUS);
    }
}
