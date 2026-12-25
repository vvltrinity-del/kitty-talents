package com.kittytalents.platform.items;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.jspecify.annotations.Nullable;

/** Finds the item inventory of a block (Forge's ITEM_HANDLER capability lookup). */
public final class ItemHandlers {
    private ItemHandlers() {}

    /**
     * The inventory of the block at {@code pos} as seen from {@code side} (null = all slots): the mod's own block
     * entities first, then any vanilla container (double chests come back whole), then Fabric's item storages.
     */
    public static @Nullable IItemHandler at(Level level, BlockPos pos, @Nullable Direction side) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof ItemHandlerProvider provider) return provider.getItemHandler(side);
        if (!(be instanceof Container)) { // another mod's machine or storage
            var storage = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(level, pos, side);
            return storage == null ? null : new StorageItemHandler(storage);
        }
        Container container = HopperBlockEntity.getContainerAt(level, pos);
        return container == null ? null : new InvWrapper(container, side);
    }
}
