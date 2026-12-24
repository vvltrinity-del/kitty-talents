package com.kittytalents.loader.neoforge.capabilities;

import com.kittytalents.loader.neoforge.items.IItemHandler;
import com.kittytalents.loader.neoforge.items.wrapper.InvWrapper;
import com.kittytalents.loader.transfer.StorageItemHandler;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;

/** Something a block offers per side: an item inventory or an energy store. */
public final class BlockCapability<T> {
    private final Map<BlockEntityType<?>, BiFunction<BlockEntity, Direction, T>> providers = new HashMap<>();

    BlockCapability() {}

    @SuppressWarnings("unchecked")
    <B extends BlockEntity> void register(BlockEntityType<B> type, BiFunction<? super B, Direction, ? extends T> provider) {
        providers.put(type, (BiFunction<BlockEntity, Direction, T>) (BiFunction<?, ?, ?>) provider);
    }

    /** NeoForge's Level#getCapability; {@code side} null means the whole block, not one face. */
    @Nullable
    @SuppressWarnings("unchecked")
    public static <T> T find(Level level, BlockCapability<T> capability, BlockPos pos, @Nullable Direction side) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be != null) {
            var provider = capability.providers.get(be.getType());
            if (provider != null) return provider.apply(be, side);
        }
        return capability == Capabilities.ItemHandler.BLOCK ? (T) findItems(level, pos, be, side) : null;
    }

    /** Vanilla containers directly (double chests come back whole), other mods' blocks through Fabric's item storages. */
    @Nullable
    private static IItemHandler findItems(Level level, BlockPos pos, @Nullable BlockEntity be, @Nullable Direction side) {
        if (be instanceof Container) {
            Container container = HopperBlockEntity.getContainerAt(level, pos);
            return container == null ? null : new InvWrapper(container, side);
        }
        var storage = ItemStorage.SIDED.find(level, pos, level.getBlockState(pos), be, side);
        return storage == null ? null : new StorageItemHandler(storage);
    }
}
