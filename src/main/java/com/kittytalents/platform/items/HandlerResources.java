package com.kittytalents.platform.items;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * One of the mod's item inventories for other mods (NeoForge's transfer API). Changes go straight into the inventory,
 * and every slot is put back if the transaction is not committed.
 */
public final class HandlerResources extends SnapshotJournal<ItemStack[]> implements ResourceHandler<ItemResource> {
    private final IItemHandlerModifiable inv;

    public HandlerResources(IItemHandlerModifiable inv) {
        this.inv = inv;
    }

    @Override
    protected ItemStack[] createSnapshot() {
        ItemStack[] all = new ItemStack[inv.getSlots()];
        for (int i = 0; i < all.length; i++) all[i] = inv.getStackInSlot(i).copy();
        return all;
    }

    @Override
    protected void revertToSnapshot(ItemStack[] all) {
        for (int i = 0; i < all.length; i++) {
            if (!ItemStack.matches(all[i], inv.getStackInSlot(i))) inv.setStackInSlot(i, all[i].copy());
        }
    }

    @Override
    public int size() { return inv.getSlots(); }

    @Override
    public ItemResource getResource(int slot) { return ItemResource.of(inv.getStackInSlot(slot)); }

    @Override
    public long getAmountAsLong(int slot) { return inv.getStackInSlot(slot).getCount(); }

    @Override
    public long getCapacityAsLong(int slot, ItemResource what) {
        return what.isEmpty() ? inv.getSlotLimit(slot) : Math.min(inv.getSlotLimit(slot), what.toStack().getMaxStackSize());
    }

    @Override
    public boolean isValid(int slot, ItemResource what) { return inv.isItemValid(slot, what.toStack()); }

    @Override
    public int insert(int slot, ItemResource what, int amount, TransactionContext transaction) {
        if (what.isEmpty() || amount <= 0) return 0;
        ItemStack stack = what.toStack(amount);
        if (inv.insertItem(slot, stack, true).getCount() >= amount) return 0;
        updateSnapshots(transaction);
        return amount - inv.insertItem(slot, stack, false).getCount();
    }

    @Override
    public int extract(int slot, ItemResource what, int amount, TransactionContext transaction) {
        if (what.isEmpty() || amount <= 0 || !what.matches(inv.getStackInSlot(slot)) || inv.extractItem(slot, amount, true).isEmpty()) return 0;
        updateSnapshots(transaction);
        return inv.extractItem(slot, amount, false).getCount();
    }
}
