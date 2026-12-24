package com.kittytalents.loader.ext;

import com.kittytalents.combat.status.FelineStatusProvider;
import com.kittytalents.loader.Attachments;
import com.kittytalents.loader.common.capabilities.Capability;
import com.kittytalents.loader.common.util.LazyOptional;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * The methods Forge adds to Entity (EntityMixin; fabric.mod.json shows them to the compiler). Their names start with kt:
 * Porting Lib adds Forge's own names, and two mods adding the same method crash the game.
 */
public interface EntityExt {
    default <T> LazyOptional<T> ktCapability(Capability<T> cap, @Nullable Direction side) {
        if (cap != FelineStatusProvider.CAPABILITY || !(this instanceof LivingEntity living)) return LazyOptional.empty();
        return LazyOptional.of(() -> living.getAttachedOrCreate(Attachments.FELINE_STATUS)).cast();
    }

    default <T> LazyOptional<T> ktCapability(Capability<T> cap) { return ktCapability(cap, null); }

    default void ktInvalidateCaps() {}

    /** A free-form tag saved with the entity (players keep it on death). */
    default CompoundTag ktPersistentData() { return ((Entity) this).getAttachedOrCreate(Attachments.PERSISTENT_DATA); }
}
