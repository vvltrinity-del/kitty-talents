package com.kittytalents.compat.tacz;

import com.kittytalents.entity.TalentedCat;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Minecraft 26.3 build: no TacZ, so the Gunsmith job has no recipes. */
final class TacZGunsmith {
    private TacZGunsmith() {}
    public static boolean isAllowedGunsmithOutput(ItemStack output, int catLevel) { return false; }
    public static List<Identifier> getAvailableRecipes(net.minecraft.world.level.Level level, int catLevel) { return List.of(); }
    public static boolean canCraftSelectedRecipe(TalentedCat cat) { return false; }
    public static boolean isStockFull(TalentedCat cat) { return false; }
    public static java.util.function.Predicate<ItemStack> materials(TalentedCat cat) { return s -> false; }
    public static boolean craftSelectedRecipe(TalentedCat cat) { return false; }
}
