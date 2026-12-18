package com.kittytalents.util;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.function.Consumer;

/**
 * The item NBT Kitty Talents keeps (stored cats, whistle command, bound cat, pins...). Since 1.20.5 an item's free-form
 * data lives in the minecraft:custom_data component, which is immutable: read a copy with {@link #get}, change it
 * with {@link #edit} or {@link #set}. The keys are the same as in 1.20.1.
 */
public final class ItemNbt {
    private ItemNbt() {}

    /** True if the item has any custom data (1.20.1's hasTag()). */
    public static boolean has(ItemStack stack) {
        return stack.has(DataComponents.CUSTOM_DATA);
    }

    /** A copy of the item's custom data (empty if none). Changes to it are not saved; use {@link #edit}. */
    public static CompoundTag get(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    public static void edit(ItemStack stack, Consumer<CompoundTag> change) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, change);
    }

    /** Replaces the custom data; an empty tag removes the component. */
    public static void set(ItemStack stack, CompoundTag tag) {
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
    }
}
