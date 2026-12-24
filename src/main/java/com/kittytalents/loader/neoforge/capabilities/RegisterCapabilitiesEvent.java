package com.kittytalents.loader.neoforge.capabilities;

import com.kittytalents.loader.bus.api.Event;
import com.kittytalents.loader.neoforge.items.IItemHandler;
import com.kittytalents.loader.neoforge.items.IItemHandlerModifiable;
import com.kittytalents.loader.transfer.HandlerItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.BiFunction;

public class RegisterCapabilitiesEvent extends Event {
    /** Item inventories also become Fabric item storages, so hoppers and other mods' pipes reach them, side by side. */
    public <T, B extends BlockEntity> void registerBlockEntity(BlockCapability<T> capability, BlockEntityType<B> type,
                                                               BiFunction<? super B, Direction, ? extends T> provider) {
        capability.register(type, provider);
        if (capability != Capabilities.ItemHandler.BLOCK) return;
        ItemStorage.SIDED.registerForBlockEntity((be, side) -> {
            IItemHandler handler = (IItemHandler) provider.apply(be, side);
            return handler instanceof IItemHandlerModifiable m ? new HandlerItemStorage(m) : null;
        }, type);
    }

    public <T, E extends Entity> void registerEntity(EntityCapability<T> capability, EntityType<E> type,
                                                     BiFunction<? super E, Direction, ? extends T> provider) {
        capability.register(type, e -> provider.apply(e, null));
    }
}
