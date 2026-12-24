package com.kittytalents.loader.transfer;

import com.kittytalents.loader.neoforge.items.IItemHandlerModifiable;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedSlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** The mod's item inventory as a Fabric item storage. The inventory's own rules decide what goes in and out. */
public final class HandlerItemStorage extends CombinedSlottedStorage<ItemVariant, SingleSlotStorage<ItemVariant>> {
    public HandlerItemStorage(IItemHandlerModifiable handler) {
        super(new ArrayList<>());
        Rollback rollback = new Rollback(handler);
        for (int i = 0; i < handler.getSlots(); i++) parts.add(new Slot(handler, i, rollback));
    }

    /** Puts the whole inventory back when a transaction is called off. */
    private static final class Rollback extends SnapshotParticipant<List<ItemStack>> {
        private final IItemHandlerModifiable handler;

        private Rollback(IItemHandlerModifiable handler) { this.handler = handler; }

        @Override
        protected List<ItemStack> createSnapshot() {
            List<ItemStack> copy = new ArrayList<>();
            for (int i = 0; i < handler.getSlots(); i++) copy.add(handler.getStackInSlot(i).copy());
            return copy;
        }

        @Override
        protected void readSnapshot(List<ItemStack> snapshot) {
            for (int i = 0; i < snapshot.size(); i++) handler.setStackInSlot(i, snapshot.get(i));
        }
    }

    private record Slot(IItemHandlerModifiable handler, int slot, Rollback rollback) implements SingleSlotStorage<ItemVariant> {
        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            ItemStack stack = resource.toStack((int) Math.min(maxAmount, resource.toStack().getMaxStackSize()));
            if (stack.isEmpty()) return 0;
            int fits = stack.getCount() - handler.insertItem(slot, stack, true).getCount();
            if (fits <= 0) return 0;
            rollback.updateSnapshots(transaction);
            return fits - handler.insertItem(slot, stack.copyWithCount(fits), false).getCount();
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            int want = (int) Math.min(maxAmount, Integer.MAX_VALUE);
            ItemStack test = handler.extractItem(slot, want, true);
            if (test.isEmpty() || !resource.matches(test)) return 0;
            rollback.updateSnapshots(transaction);
            return handler.extractItem(slot, want, false).getCount();
        }

        @Override public boolean isResourceBlank() { return handler.getStackInSlot(slot).isEmpty(); }

        @Override public ItemVariant getResource() { return ItemVariant.of(handler.getStackInSlot(slot)); }

        @Override public long getAmount() { return handler.getStackInSlot(slot).getCount(); }

        @Override public long getCapacity() { return handler.getSlotLimit(slot); }
    }
}
