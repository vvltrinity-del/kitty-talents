package com.kittytalents.platform.items;

import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;

/** Block entities and entities that expose an item inventory per side (Forge's ITEM_HANDLER capability). */
public interface ItemHandlerProvider {
    /** {@code side} null = internal access (all slots). Null result = no inventory on that side. */
    @Nullable IItemHandler getItemHandler(@Nullable Direction side);
}
