package com.kittytalents.compat.tacz;

import com.kittytalents.entity.TalentedCat;
import com.kittytalents.work.WorkInventoryHelper;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.crafting.GunSmithTableIngredient;
import com.tacz.guns.crafting.GunSmithTableRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Handles Gunsmith job recipe discovery and crafting for TacZ.
 * Strictly allows Ammo (Cat Level 10+) and Attachments (Cat Level 25+) only.
 * Firearm (IGun) recipes are strictly excluded.
 */
public class TacZGunsmith {

    public static boolean isAllowedGunsmithOutput(ItemStack output, int catLevel) {
        if (output == null || output.isEmpty()) return false;
        // Never allow crafting guns
        if (IGun.getIGunOrNull(output) != null) {
            return false;
        }
        // Ammo & AmmoBoxes allowed at Level 10+
        if (IAmmo.getIAmmoOrNull(output) != null || output.getItem() instanceof IAmmoBox) {
            return catLevel >= 10;
        }
        // Attachments allowed at Level 25+
        if (IAttachment.getIAttachmentOrNull(output) != null) {
            return catLevel >= 25;
        }
        return false;
    }

    /** From the game's own recipes: TimelessAPI.getAllRecipes() is an empty list by now, so a Gunsmith never made anything. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Map<ResourceLocation, GunSmithTableRecipe> allRecipes(net.minecraft.world.level.Level level) {
        Map<ResourceLocation, GunSmithTableRecipe> out = new java.util.TreeMap<>();
        var type = net.minecraft.core.registries.BuiltInRegistries.RECIPE_TYPE.get(ResourceLocation.fromNamespaceAndPath("tacz", "gun_smith_table_crafting"));
        if (type == null) return out;
        for (Object o : level.getRecipeManager().getAllRecipesFor((net.minecraft.world.item.crafting.RecipeType) type)) {
            var holder = (net.minecraft.world.item.crafting.RecipeHolder<?>) o;
            if (holder.value() instanceof GunSmithTableRecipe recipe) out.put(holder.id(), recipe);
        }
        return out;
    }

    public static List<ResourceLocation> getAvailableRecipes(net.minecraft.world.level.Level level, int catLevel) {
        List<ResourceLocation> result = new ArrayList<>();
        Map<ResourceLocation, GunSmithTableRecipe> all = allRecipes(level);
        for (Map.Entry<ResourceLocation, GunSmithTableRecipe> entry : all.entrySet()) {
            GunSmithTableRecipe recipe = entry.getValue();
            if (recipe != null && isAllowedGunsmithOutput(recipe.getOutput(), catLevel)) {
                result.add(entry.getKey());
            }
        }
        return result;
    }

    public static GunSmithTableRecipe resolveRecipeForCat(TalentedCat cat) {
        int level = cat.getCatLevel();
        Map<ResourceLocation, GunSmithTableRecipe> all = allRecipes(cat.level());
        if (all.isEmpty()) return null;
        String selectedId = cat.getJobData().getSelectedRecipeId();
        if (selectedId != null && !selectedId.isEmpty()) {
            GunSmithTableRecipe selected = all.get(ResourceLocation.tryParse(selectedId));
            if (selected != null && isAllowedGunsmithOutput(selected.getOutput(), level)) return selected;
        }
        // Auto-select: if the cat has an equipped gun, prefer crafting matching ammo for it
        ItemStack gun = cat.getEquippedWeapon();

        if (!gun.isEmpty() && IGun.getIGunOrNull(gun) != null) {
            for (GunSmithTableRecipe recipe : all.values()) {
                ItemStack out = recipe.getOutput();
                if (isAllowedGunsmithOutput(out, level) && TacZCompat.isMatchingAmmo(gun, out)) {
                    if (belowTarget(cat, recipe) && hasIngredientsAvailable(cat, recipe)) {
                        return recipe;
                    }
                }
            }
        }

        for (GunSmithTableRecipe recipe : choices(cat, all)) {
            if (belowTarget(cat, recipe) && hasIngredientsAvailable(cat, recipe)) return recipe;
        }
        return null;
    }

    /**
     * What it may make now. Something it makes already lies in the station, the pack or a linked output: it makes more of
     * that. So a sample tells it what to make, and it doesn't turn all material into every kind of ammo.
     */
    private static List<GunSmithTableRecipe> choices(TalentedCat cat, Map<ResourceLocation, GunSmithTableRecipe> all) {
        int level = cat.getCatLevel();
        String selectedId = cat.getJobData().getSelectedRecipeId();
        GunSmithTableRecipe selected = selectedId == null || selectedId.isEmpty() ? null : all.get(ResourceLocation.tryParse(selectedId));
        if (selected != null && isAllowedGunsmithOutput(selected.getOutput(), level)) return List.of(selected);
        List<GunSmithTableRecipe> allowed = new ArrayList<>();
        for (GunSmithTableRecipe recipe : all.values()) if (isAllowedGunsmithOutput(recipe.getOutput(), level)) allowed.add(recipe);
        List<GunSmithTableRecipe> sampled = allowed.stream().filter(r -> stockOf(cat, r.getOutput()) > 0).toList();
        return sampled.isEmpty() ? allowed : sampled;
    }

    /** It has as much as its owner wants of everything it makes. */
    public static boolean isStockFull(TalentedCat cat) {
        List<GunSmithTableRecipe> choices = choices(cat, allRecipes(cat.level()));
        return !choices.isEmpty() && choices.stream().noneMatch(r -> belowTarget(cat, r));
    }

    /** What goes into the things it may make now. */
    public static java.util.function.Predicate<ItemStack> materials(TalentedCat cat) {
        List<Ingredient> used = new ArrayList<>();
        for (GunSmithTableRecipe recipe : choices(cat, allRecipes(cat.level()))) {
            if (recipe.getInputs() != null) for (GunSmithTableIngredient in : recipe.getInputs()) used.add(in.getIngredient());
        }
        return s -> used.stream().anyMatch(i -> i.test(s));
    }

    private static boolean belowTarget(TalentedCat cat, GunSmithTableRecipe recipe) {
        int target = cat.getJobData().getStockTarget();
        return target <= 0 || stockOf(cat, recipe.getOutput()) < target;
    }

    public static boolean canCraftSelectedRecipe(TalentedCat cat) {
        GunSmithTableRecipe recipe = resolveRecipeForCat(cat);
        return recipe != null && belowTarget(cat, recipe) && hasIngredientsAvailable(cat, recipe);
    }

    public static boolean craftSelectedRecipe(TalentedCat cat) {
        GunSmithTableRecipe recipe = resolveRecipeForCat(cat);
        if (recipe == null) return false;
        if (!isAllowedGunsmithOutput(recipe.getOutput(), cat.getCatLevel())) {
            return false;
        }

        List<GunSmithTableIngredient> inputs = recipe.getInputs();
        if (inputs == null || inputs.isEmpty()) return false;

        // Ensure all ingredients are in catPack (pulling from linked inputs / station if needed)
        for (GunSmithTableIngredient req : inputs) {
            Ingredient ing = req.getIngredient();
            int needed = req.getCount();
            int inPack = countMatchingInContainer(cat.getCatPack(), ing);
            if (inPack < needed) {
                int toPull = needed - inPack;
                WorkInventoryHelper.pullToCatPack(cat, stack -> ing.test(stack), toPull);
                inPack = countMatchingInContainer(cat.getCatPack(), ing);
                if (inPack < needed) {
                    return false;
                }
            }
        }

        // Consume ingredients from catPack
        for (GunSmithTableIngredient req : inputs) {
            Ingredient ing = req.getIngredient();
            int remaining = req.getCount();
            SimpleContainer pack = cat.getCatPack();
            for (int i = 0; i < pack.getContainerSize() && remaining > 0; i++) {
                ItemStack s = pack.getItem(i);
                if (!s.isEmpty() && ing.test(s)) {
                    int take = Math.min(remaining, s.getCount());
                    s.shrink(take);
                    if (s.isEmpty()) pack.setItem(i, ItemStack.EMPTY);
                    remaining -= take;
                }
            }
        }

        // Only what it made leaves for the station: the pack may hold the owner's own things.
        ItemStack rem = WorkInventoryHelper.insertIntoDepot(cat, recipe.getOutput().copy());
        if (!rem.isEmpty()) rem = cat.getCatPack().addItem(rem);
        if (!rem.isEmpty()) cat.spawnAtLocation(rem);
        return true;
    }

    /** Only looks: pulling here left bits of every recipe it tried in the cat's pack. */
    private static boolean hasIngredientsAvailable(TalentedCat cat, GunSmithTableRecipe recipe) {
        List<GunSmithTableIngredient> inputs = recipe.getInputs();
        if (inputs == null || inputs.isEmpty()) return false;
        for (GunSmithTableIngredient req : inputs) {
            Ingredient ing = req.getIngredient();
            if (WorkInventoryHelper.countSupply(cat, ing) < req.getCount()) return false;
        }
        return true;
    }

    private static int countMatchingInContainer(SimpleContainer container, Ingredient ingredient) {
        int total = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack s = container.getItem(i);
            if (!s.isEmpty() && ingredient.test(s)) {
                total += s.getCount();
            }
        }
        return total;
    }

    /** What it made is in the station or a linked output by now, not in its pack. */
    private static int stockOf(TalentedCat cat, ItemStack output) {
        return WorkInventoryHelper.countEverywhere(cat, s -> ItemStack.isSameItemSameComponents(s, output));
    }
}
