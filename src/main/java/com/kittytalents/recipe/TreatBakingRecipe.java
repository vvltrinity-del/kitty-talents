package com.kittytalents.recipe;

import com.kittytalents.registry.ModRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Treat Oven recipe (type: "kittytalents:treat_baking"): up to three shapeless ingredients, a result, a cook time
 * (default 160 ticks) and experience. Matches the first three slots of the oven's input.
 */
public class TreatBakingRecipe implements Recipe<KittyRecipeInput> {
    private final List<Ingredient> ingredients;
    private final ItemStackTemplate result;
    private final int cookTime;
    private final float experience;

    public TreatBakingRecipe(List<Ingredient> ingredients, ItemStackTemplate result, int cookTime, float experience) {
        this.ingredients = List.copyOf(ingredients);
        this.result = result;
        this.cookTime = Math.max(20, cookTime);
        this.experience = experience;
    }

    public int getCookTime() { return cookTime; }
    public float getExperience() { return experience; }
    public ItemStack getResult() { return result.create(); }
    public ItemStackTemplate getResultTemplate() { return result; }
    public List<Ingredient> getIngredients() { return ingredients; }

    /** Shapeless: every non-empty input among the first three slots is used by exactly one ingredient. */
    @Override
    public boolean matches(KittyRecipeInput input, Level level) {
        List<ItemStack> inputs = new ArrayList<>();
        for (int i = 0; i < Math.min(3, input.size()); i++) {
            ItemStack s = input.getItem(i);
            if (!s.isEmpty()) inputs.add(s);
        }
        if (inputs.size() != ingredients.size()) return false;
        boolean[] matched = new boolean[inputs.size()];
        for (Ingredient ing : ingredients) {
            boolean found = false;
            for (int i = 0; i < inputs.size(); i++) {
                if (!matched[i] && ing.test(inputs.get(i))) {
                    matched[i] = true;
                    found = true;
                    break;
                }
            }
            if (!found) return false;
        }
        return true;
    }

    @Override
    public ItemStack assemble(KittyRecipeInput input) {
        return result.create();
    }

    @Override public boolean showNotification() { return false; }
    @Override public String group() { return ""; }
    @Override public PlacementInfo placementInfo() { return PlacementInfo.NOT_PLACEABLE; }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.CRAFTING_MISC; }
    @Override public boolean isSpecial() { return true; }

    @Override
    public RecipeSerializer<TreatBakingRecipe> getSerializer() {
        return ModRecipes.TREAT_BAKING_SERIALIZER.get();
    }

    @Override
    public RecipeType<TreatBakingRecipe> getType() {
        return ModRecipes.TREAT_BAKING_TYPE.get();
    }

    public static final MapCodec<TreatBakingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC.listOf(1, 3).fieldOf("ingredients").forGetter(TreatBakingRecipe::getIngredients),
            KittyRecipeCodecs.RESULT.fieldOf("result").forGetter(TreatBakingRecipe::getResultTemplate),
            Codec.INT.optionalFieldOf("cook_time", 160).forGetter(TreatBakingRecipe::getCookTime),
            Codec.FLOAT.optionalFieldOf("experience", 0.35F).forGetter(TreatBakingRecipe::getExperience)
    ).apply(i, TreatBakingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, TreatBakingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), TreatBakingRecipe::getIngredients,
            ItemStackTemplate.STREAM_CODEC, TreatBakingRecipe::getResultTemplate,
            ByteBufCodecs.VAR_INT, TreatBakingRecipe::getCookTime,
            ByteBufCodecs.FLOAT, TreatBakingRecipe::getExperience,
            TreatBakingRecipe::new);

    public static RecipeSerializer<TreatBakingRecipe> serializer() {
        return new RecipeSerializer<>(CODEC, STREAM_CODEC);
    }
}
