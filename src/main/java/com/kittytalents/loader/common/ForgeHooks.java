package com.kittytalents.loader.common;

import com.kittytalents.loader.ItemExt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

public final class ForgeHooks {
    private ForgeHooks() {}

    public static int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType) { return ItemExt.burnTime(stack); }
}
