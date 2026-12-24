package com.kittytalents.loader;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

/** The methods NeoForge adds to ItemStack. */
public final class ItemExt {
    private ItemExt() {}

    /** How long the item burns in a furnace, in ticks; 0 when it is no fuel. */
    public static int burnTime(ItemStack stack) {
        return stack.isEmpty() ? 0 : AbstractFurnaceBlockEntity.getFuel().getOrDefault(stack.getItem(), 0);
    }

    /** What stays behind when the item is used up: the bucket of a lava bucket. */
    public static ItemStack craftingRemainder(ItemStack stack) {
        return stack.getRecipeRemainder();
    }

    public static FoodProperties food(ItemStack stack) {
        return stack.get(DataComponents.FOOD);
    }
}
