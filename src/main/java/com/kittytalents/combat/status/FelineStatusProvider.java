package com.kittytalents.combat.status;

import com.kittytalents.platform.Attachments;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;

import java.util.Optional;

/** Feline statuses on a living entity: a Fabric data attachment (the Forge build used a capability). */
public final class FelineStatusProvider {
    public static final Identifier IDENTIFIER = Identifier.fromNamespaceAndPath("kittytalents", "feline_statuses");

    private FelineStatusProvider() {}

    /** The entity's statuses if it has any attached; never creates the attachment. */
    public static Optional<IFelineStatusCapability> of(LivingEntity entity) {
        return Optional.ofNullable(entity.getAttached(Attachments.FELINE_STATUS));
    }

    /** The entity's statuses, attaching an empty holder first if needed (for applying a status). */
    public static Optional<IFelineStatusCapability> orCreate(LivingEntity entity) {
        return Optional.of(Attachments.felineStatus(entity));
    }

    /** The entity's statuses, or null if it has none. */
    public static @org.jspecify.annotations.Nullable IFelineStatusCapability existing(LivingEntity entity) {
        return of(entity).orElse(null);
    }
}
