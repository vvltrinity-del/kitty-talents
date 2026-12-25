package com.kittytalents.loader.transfer;

import com.kittytalents.loader.neoforge.items.IItemHandler;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Another mod's item storage as the slots the cats' jobs work with. */
public final class StorageItemHandler implements IItemHandler {
    private final Storage<ItemVariant> storage;
    private final List<StorageView<ItemVariant>> views = new ArrayList<>();
    private final boolean fixedSlots;

    public StorageItemHandler(Storage<ItemVariant> storage) {
        this.storage = storage;
        fixedSlots = storage instanceof SlottedStorage<ItemVariant>;
        if (storage instanceof SlottedStorage<ItemVariant> slotted) views.addAll(slotted.getSlots());
        else for (StorageView<ItemVariant> v : storage) views.add(v);
    }

    /** A storage without fixed slots only shows what it holds: one more, empty slot is where something new goes in. */
    @Override
    public int getSlots() { return fixedSlots ? views.size() : views.size() + 1; }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (slot < 0 || slot >= views.size()) return ItemStack.EMPTY;
        StorageView<ItemVariant> v = views.get(slot);
        return v.isResourceBlank() ? ItemStack.EMPTY : v.getResource().toStack((int) Math.min(v.getAmount(), v.getResource().toStack().getMaxStackSize()));
    }

    /** The storage picks where the items go. */
    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !storage.supportsInsertion()) return stack;
        try (Transaction t = Transaction.openOuter()) {
            long in = storage.insert(ItemVariant.of(stack), stack.getCount(), t);
            if (!simulate) t.commit();
            return in >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - (int) in);
        }
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        ItemStack there = getStackInSlot(slot);
        if (there.isEmpty() || amount <= 0) return ItemStack.EMPTY;
        ItemVariant what = ItemVariant.of(there);
        try (Transaction t = Transaction.openOuter()) {
            long most = Math.min(amount, there.getMaxStackSize());
            // Without fixed slots a view may be gone after the first change; the storage itself finds the item.
            long out = fixedSlots ? views.get(slot).extract(what, most, t) : storage.extract(what, most, t);
            if (!simulate) t.commit();
            return out <= 0 ? ItemStack.EMPTY : what.toStack((int) out);
        }
    }

    @Override
    public int getSlotLimit(int slot) {
        return slot < 0 || slot >= views.size() ? 64 : (int) Math.min(views.get(slot).getCapacity(), Integer.MAX_VALUE);
    }
}
