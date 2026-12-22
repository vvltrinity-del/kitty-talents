package com.kittytalents.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

import java.util.List;

/** The ingredient slots of a Treat Oven. */
public record KittyRecipeInput(List<ItemStack> items) implements RecipeInput {
    @Override
    public ItemStack getItem(int slot) { return items.get(slot); }

    @Override
    public int size() { return items.size(); }
}
