package com.kittytalents.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/** Item NBT under the same names as on 1.21.1, where it lives in a component, so shared code reads the same. */
public final class ItemNbt {
    private ItemNbt() {}

    public static boolean has(ItemStack stack) { return stack.hasTag(); }

    /** A copy; changes to it are not saved, use {@link #edit}. */
    public static CompoundTag get(ItemStack stack) {
        return stack.getTag() == null ? new CompoundTag() : stack.getTag().copy();
    }

    public static void edit(ItemStack stack, Consumer<CompoundTag> change) {
        CompoundTag tag = get(stack);
        change.accept(tag);
        set(stack, tag);
    }

    public static void set(ItemStack stack, CompoundTag tag) { stack.setTag(tag.isEmpty() ? null : tag); }
}
