package com.kittytalents.loader.neoforge.items;

import net.minecraft.world.item.ItemStack;

/** A slotted item inventory (the Forge IItemHandler contract the mod's code is written against). */
public interface IItemHandler {
    int getSlots();

    ItemStack getStackInSlot(int slot);

    /** Returns what did not fit; never modifies {@code stack}. */
    ItemStack insertItem(int slot, ItemStack stack, boolean simulate);

    ItemStack extractItem(int slot, int amount, boolean simulate);

    int getSlotLimit(int slot);

    default boolean isItemValid(int slot, ItemStack stack) {
        return true;
    }
}
