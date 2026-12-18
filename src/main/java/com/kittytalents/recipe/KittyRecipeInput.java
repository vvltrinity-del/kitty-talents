package com.kittytalents.recipe;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

/** The first {@code size} slots of a block's container, as a recipe input (26.x recipes take a RecipeInput). */
public record KittyRecipeInput(Container container, int size) implements RecipeInput {
    public KittyRecipeInput(Container container) {
        this(container, container.getContainerSize());
    }

    @Override
    public ItemStack getItem(int index) {
        return index < size && index < container.getContainerSize() ? container.getItem(index) : ItemStack.EMPTY;
    }
}
