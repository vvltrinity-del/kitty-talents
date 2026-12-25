package com.kittytalents.combat.status;

import com.kittytalents.combat.FelineStatusType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.capabilities.AutoRegisterCapability;
import net.minecraftforge.common.util.INBTSerializable;

@AutoRegisterCapability
public interface IFelineStatusCapability extends INBTSerializable<CompoundTag> {
    /** @param by the entity that caused it, or null */
    void apply(FelineStatusType status, int power, int durationTicks, @javax.annotation.Nullable java.util.UUID by);
    @javax.annotation.Nullable java.util.UUID getSource(FelineStatusType status);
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
