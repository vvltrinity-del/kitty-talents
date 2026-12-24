package com.kittytalents.recipe;

import com.kittytalents.registry.ModRecipes;
import net.minecraft.core.NonNullList;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Data-driven recipe for the Treat Oven (type: "kittytalents:treat_baking").
 */
public class TreatBakingRecipe implements Recipe<RecipeInput> {
    private final NonNullList<Ingredient> ingredients;
    private final ItemStack result;
    private final int cookTime;
    private final float experience;

    public TreatBakingRecipe(NonNullList<Ingredient> ingredients, ItemStack result, int cookTime, float experience) {
        this.ingredients = ingredients;
        this.result = result;
        this.cookTime = Math.max(20, cookTime);
        this.experience = experience;
    }

    public int getCookTime() { return cookTime; }
    public float getExperience() { return experience; }
    public ItemStack getResult() { return result; }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return ingredients;
    }

    /**
     * Checks if inputs in slots 0..2 of the container satisfy all recipe ingredients (shapeless).
     */
    @Override
    public boolean matches(RecipeInput container, Level level) {
        List<ItemStack> inputs = new ArrayList<>();
        int slotCount = Math.min(3, container.size());
        for (int i = 0; i < slotCount; i++) {
            ItemStack s = container.getItem(i);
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
    public ItemStack assemble(RecipeInput container, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.TREAT_BAKING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.TREAT_BAKING_TYPE.get();
    }

    private static NonNullList<Ingredient> copy(java.util.List<Ingredient> ingredients) {
        return NonNullList.of(Ingredient.EMPTY, ingredients.toArray(new Ingredient[0]));
    }

    public static class Serializer implements RecipeSerializer<TreatBakingRecipe> {
        private static final MapCodec<TreatBakingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Ingredient.CODEC_NONEMPTY.listOf(1, 3).fieldOf("ingredients").forGetter(r -> r.ingredients),
                KittyRecipeCodecs.STACK.codec().fieldOf("result").forGetter(r -> r.result),
                Codec.INT.optionalFieldOf("cook_time", 160).forGetter(r -> r.cookTime),
                Codec.FLOAT.optionalFieldOf("experience", 0.35F).forGetter(r -> r.experience)
        ).apply(i, (ingredients, result, cookTime, experience) ->
                new TreatBakingRecipe(copy(ingredients), result, cookTime, experience)));
        private static final StreamCodec<RegistryFriendlyByteBuf, TreatBakingRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), r -> r.ingredients,
                ItemStack.STREAM_CODEC, r -> r.result,
                ByteBufCodecs.VAR_INT, r -> r.cookTime,
                ByteBufCodecs.FLOAT, r -> r.experience,
                (ingredients, result, cookTime, experience) ->
                        new TreatBakingRecipe(copy(ingredients), result, cookTime, experience));

        @Override
        public MapCodec<TreatBakingRecipe> codec() { return CODEC; }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, TreatBakingRecipe> streamCodec() { return STREAM_CODEC; }
    }
}
