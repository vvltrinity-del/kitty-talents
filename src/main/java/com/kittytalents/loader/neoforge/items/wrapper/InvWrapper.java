package com.kittytalents.loader.neoforge.items.wrapper;

import com.kittytalents.loader.neoforge.items.IItemHandlerModifiable;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import javax.annotation.Nullable;

/** A vanilla Container as an item handler; for a WorldlyContainer and a side, only that side's slots. */
public class InvWrapper implements IItemHandlerModifiable {
    private final Container inv;
    @Nullable
    private final int[] slots;
    @Nullable
    private final Direction side;

    public InvWrapper(Container inv) {
        this(inv, null);
    }

    public InvWrapper(Container inv, @Nullable Direction side) {
        this.inv = inv;
        this.side = side;
        this.slots = side != null && inv instanceof WorldlyContainer w ? w.getSlotsForFace(side) : null;
    }

    private int slot(int i) {
        return slots == null ? i : slots[i];
    }

    @Override
    public int getSlots() {
        return slots == null ? inv.getContainerSize() : slots.length;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        return inv.getItem(slot(i));
    }

    @Override
    public void setStackInSlot(int i, ItemStack stack) {
        inv.setItem(slot(i), stack);
        inv.setChanged();
    }

    @Override
    public int getSlotLimit(int i) {
        return inv.getMaxStackSize();
    }

    @Override
    public boolean isItemValid(int i, ItemStack stack) {
        int s = slot(i);
        if (!inv.canPlaceItem(s, stack)) return false;
        return !(side != null && inv instanceof WorldlyContainer w) || w.canPlaceItemThroughFace(s, stack, side);
    }

    @Override
    public ItemStack insertItem(int i, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !isItemValid(i, stack)) return stack;
        int s = slot(i);
        ItemStack existing = inv.getItem(s);
        int limit = Math.min(inv.getMaxStackSize(), stack.getMaxStackSize());
        if (!existing.isEmpty()) {
            if (!ItemStack.isSameItemSameComponents(existing, stack)) return stack;
            limit -= existing.getCount();
        }
        if (limit <= 0) return stack;
        int moved = Math.min(limit, stack.getCount());
        if (!simulate) {
            if (existing.isEmpty()) inv.setItem(s, stack.copyWithCount(moved));
            else existing.grow(moved);
            inv.setChanged();
        }
        return moved == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - moved);
    }

    @Override
    public ItemStack extractItem(int i, int amount, boolean simulate) {
        if (amount <= 0) return ItemStack.EMPTY;
        int s = slot(i);
        ItemStack existing = inv.getItem(s);
        if (existing.isEmpty()) return ItemStack.EMPTY;
        if (side != null && inv instanceof WorldlyContainer w && !w.canTakeItemThroughFace(s, existing, side)) return ItemStack.EMPTY;
        int n = Math.min(amount, existing.getCount());
        if (simulate) return existing.copyWithCount(n);
        ItemStack out = inv.removeItem(s, n);
        inv.setChanged();
        return out;
    }
}
