package com.kittytalents.loader.ext;

import com.kittytalents.KittyTalents;
import com.kittytalents.loader.items.IItemHandler;
import com.kittytalents.loader.items.wrapper.InvWrapper;
import com.kittytalents.loader.transfer.StorageItemHandler;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.jetbrains.annotations.Nullable;

/** The item inventories of blocks that aren't ours. */
final class BlockItems {
    private BlockItems() {}

    /** Vanilla containers directly (double chests come back whole), other mods' blocks through Fabric's item storages. */
    @Nullable
    static IItemHandler find(BlockEntity be, @Nullable Direction side) {
        Level level = be.getLevel();
        // The mod's own blocks answer for themselves, and their Fabric storage asks them: looking there again would never end.
        if (level == null || BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()).getNamespace().equals(KittyTalents.MODID)) return null;
        if (be instanceof Container) {
            Container container = HopperBlockEntity.getContainerAt(level, be.getBlockPos());
            return container == null ? null : new InvWrapper(container, side);
        }
        var storage = ItemStorage.SIDED.find(level, be.getBlockPos(), be.getBlockState(), be, side);
        return storage == null ? null : new StorageItemHandler(storage);
    }
}
