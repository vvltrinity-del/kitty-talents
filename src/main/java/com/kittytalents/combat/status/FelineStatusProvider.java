package com.kittytalents.combat.status;

import com.kittytalents.loader.common.capabilities.Capability;

/** Where the feline statuses live on any living entity. Kept as a Fabric attachment ({@link com.kittytalents.loader.Attachments}). */
public final class FelineStatusProvider {
    private FelineStatusProvider() {}

    public static final Capability<IFelineStatusCapability> CAPABILITY = new Capability<>("feline_statuses");

    /** The entity's statuses, or null if it has none. */
    @javax.annotation.Nullable
    public static IFelineStatusCapability existing(net.minecraft.world.entity.LivingEntity entity) {
        return entity.ktCapability(CAPABILITY).orElse(null);
    }
}
