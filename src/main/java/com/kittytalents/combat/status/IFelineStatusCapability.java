package com.kittytalents.combat.status;

import com.kittytalents.combat.FelineStatusType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

public interface IFelineStatusCapability {
    CompoundTag serializeNBT(net.minecraft.core.HolderLookup.Provider registries);

    void deserializeNBT(net.minecraft.core.HolderLookup.Provider registries, CompoundTag nbt);

    void apply(FelineStatusType status, int power, int durationTicks);
    boolean has(FelineStatusType status);
    int getPower(FelineStatusType status);
    void remove(FelineStatusType status);
    void clear();
    boolean isEmpty();
    CompoundTag getActiveStatuses();
    void tick(LivingEntity entity, StatusTickHandler tickHandler);

    @FunctionalInterface
    interface StatusTickHandler {
        void execute(LivingEntity entity, FelineStatusType status, int power, int ticksRemaining);
    }
}
