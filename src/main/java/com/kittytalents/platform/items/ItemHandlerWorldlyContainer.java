package com.kittytalents.platform.items;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/**
 * Exposes a Fabric block entity's {@link ItemStackHandler} as a vanilla {@link WorldlyContainer} so hoppers and
 * Fabric Transfer API pipes ({@code ItemStorage.SIDED}) interact with it automatically.
 *
 * <p>Internal Kitty Talents lookups ({@link ItemHandlers#at}) still check {@link ItemHandlerProvider} first.</p>
 */
public interface ItemHandlerWorldlyContainer extends WorldlyContainer, ItemHandlerProvider {
    ItemStackHandler getInventory();

    @Override
    default int getContainerSize() {
        return getInventory().getSlots();
    }

    @Override
    default boolean isEmpty() {
        ItemStackHandler inv = getInventory();
        for (int i = 0; i < inv.getSlots(); i++) {
            if (!inv.getStackInSlot(i).isEmpty()) return false;
        }
        return true;
    }

    @Override
    default ItemStack getItem(int slot) {
        ItemStackHandler inv = getInventory();
        return slot >= 0 && slot < inv.getSlots() ? inv.getStackInSlot(slot) : ItemStack.EMPTY;
    }

    @Override
    default ItemStack removeItem(int slot, int amount) {
        ItemStackHandler inv = getInventory();
        if (slot < 0 || slot >= inv.getSlots() || amount <= 0) return ItemStack.EMPTY;
        return inv.extractItem(slot, amount, false);
    }

    @Override
    default ItemStack removeItemNoUpdate(int slot) {
        ItemStackHandler inv = getInventory();
        if (slot < 0 || slot >= inv.getSlots()) return ItemStack.EMPTY;
        ItemStack current = inv.getStackInSlot(slot);
        if (current.isEmpty()) return ItemStack.EMPTY;
        inv.setStackInSlot(slot, ItemStack.EMPTY);
        return current;
    }

    @Override
    default void setItem(int slot, ItemStack stack) {
        ItemStackHandler inv = getInventory();
        if (slot < 0 || slot >= inv.getSlots()) return;
        inv.setStackInSlot(slot, stack);
    }

    @Override
    default boolean canPlaceItem(int slot, ItemStack stack) {
        ItemStackHandler inv = getInventory();
        return slot >= 0 && slot < inv.getSlots() && inv.isItemValid(slot, stack);
    }

    @Override
    default boolean stillValid(Player player) {
        if (this instanceof BlockEntity be) {
            return Container.stillValidBlockEntity(be, player);
        }
        return true;
    }

    @Override
    default void clearContent() {
        ItemStackHandler inv = getInventory();
        for (int i = 0; i < inv.getSlots(); i++) {
            inv.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    @Override
    default int[] getSlotsForFace(Direction side) {
        int n = getInventory().getSlots();
        int[] slots = new int[n];
        for (int i = 0; i < n; i++) slots[i] = i;
        return slots;
    }

    @Override
    default boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    default boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return true;
    }
}
