package com.kittytalents.combat.status;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@Mod.EventBusSubscriber(modid = "kittytalents")
public class FelineStatusProvider implements ICapabilitySerializable<CompoundTag> {
    public static final Identifier IDENTIFIER = Identifier.fromNamespaceAndPath("kittytalents", "feline_statuses");
    public static final Capability<IFelineStatusCapability> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {});

    private final IFelineStatusCapability instance = new FelineStatusHolder();
    private final LazyOptional<IFelineStatusCapability> optional = LazyOptional.of(() -> instance);

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        return cap == CAPABILITY ? optional.cast() : LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT(net.minecraft.core.HolderLookup.Provider registries) {
        return instance.serializeNBT(registries);
    }

    @Override
    public void deserializeNBT(net.minecraft.core.HolderLookup.Provider registries, CompoundTag nbt) {
        instance.deserializeNBT(registries, nbt);
    }

    public void invalidate() {
        optional.invalidate();
    }

    /** The entity's statuses, or null if it has none. */
    @Nullable
    public static IFelineStatusCapability existing(LivingEntity entity) {
        return entity.getCapability(CAPABILITY).resolve().orElse(null);
    }

    @SubscribeEvent
    public static void attachCapabilities(AttachCapabilitiesEvent.Entities event) {
        if (event.getObject() instanceof LivingEntity) {
            event.addCapability(IDENTIFIER, new FelineStatusProvider());
        }
    }
}
