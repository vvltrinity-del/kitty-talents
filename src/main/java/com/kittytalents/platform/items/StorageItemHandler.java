package com.kittytalents.platform.items;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Another mod's item storage (NeoForge's transfer API) as the slots the cats' jobs work with. */
public final class StorageItemHandler implements IItemHandler {
    private final ResourceHandler<ItemResource> storage;

    public StorageItemHandler(ResourceHandler<ItemResource> storage) {
        this.storage = storage;
    }

    @Override
    public int getSlots() { return storage.size(); }

    private boolean has(int slot) { return slot >= 0 && slot < storage.size(); }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (!has(slot)) return ItemStack.EMPTY;
        ItemResource what = storage.getResource(slot);
        if (what.isEmpty()) return ItemStack.EMPTY;
        ItemStack one = what.toStack();
        return one.copyWithCount(Math.min(storage.getAmountAsInt(slot), one.getMaxStackSize()));
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !has(slot)) return stack;
        try (Transaction t = Transaction.openRoot()) {
            int in = storage.insert(slot, ItemResource.of(stack), stack.getCount(), t);
            if (!simulate) t.commit();
            return in >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - in);
        }
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        ItemStack there = getStackInSlot(slot);
        if (there.isEmpty() || amount <= 0) return ItemStack.EMPTY;
        try (Transaction t = Transaction.openRoot()) {
            int out = storage.extract(slot, ItemResource.of(there), Math.min(amount, there.getMaxStackSize()), t);
            if (!simulate) t.commit();
            return out <= 0 ? ItemStack.EMPTY : there.copyWithCount(out);
        }
    }

    @Override
    public int getSlotLimit(int slot) {
        return has(slot) ? storage.getCapacityAsInt(slot, storage.getResource(slot)) : 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return has(slot) && storage.isValid(slot, ItemResource.of(stack));
    }
}
