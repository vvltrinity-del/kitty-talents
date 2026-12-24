package com.kittytalents.loader.ext;

import com.kittytalents.loader.common.capabilities.Capability;
import com.kittytalents.loader.common.capabilities.ForgeCapabilities;
import com.kittytalents.loader.common.util.LazyOptional;
import com.kittytalents.loader.items.IItemHandler;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The methods Forge adds to BlockEntity (BlockEntityMixin; fabric.mod.json shows them to the compiler). */
public interface BlockEntityExt {
    /** Overridden by the mod's own blocks. Any other block offers what {@link BlockItems} finds; {@code side} null is the whole block. */
    default <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap != ForgeCapabilities.ITEM_HANDLER) return LazyOptional.empty();
        IItemHandler items = BlockItems.find((BlockEntity) this, side);
        return items == null ? LazyOptional.empty() : LazyOptional.of(() -> items).cast();
    }

    default <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap) { return getCapability(cap, null); }

    /** The block entity is gone: called when it is removed or its chunk unloads. */
    default void invalidateCaps() {}

    /** Server side: placed, or loaded with its chunk. */
    default void onLoad() {}

    /** Server side: its chunk unloads, or it was removed. */
    default void onChunkUnloaded() {}
}
