package com.kittytalents.registry;

import com.kittytalents.KittyTalents;
import com.kittytalents.recipe.HabitatProductionRecipe;
import com.kittytalents.recipe.TreatBakingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import com.kittytalents.loader.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.BuiltInRegistries;
import com.kittytalents.loader.neoforge.registries.DeferredHolder;

public class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, KittyTalents.MODID);

    public static final DeferredRegister<RecipeType<?>> TYPES =
            DeferredRegister.create(BuiltInRegistries.RECIPE_TYPE, KittyTalents.MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<HabitatProductionRecipe>> HABITAT_PRODUCTION_TYPE =
            TYPES.register("habitat_production", () -> new RecipeType<>() {
                @Override
                public String toString() {
                    return KittyTalents.MODID + ":habitat_production";
                }
            });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<HabitatProductionRecipe>> HABITAT_PRODUCTION_SERIALIZER =
            SERIALIZERS.register("habitat_production", HabitatProductionRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<TreatBakingRecipe>> TREAT_BAKING_TYPE =
            TYPES.register("treat_baking", () -> new RecipeType<>() {
                @Override
                public String toString() {
                    return KittyTalents.MODID + ":treat_baking";
                }
            });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<TreatBakingRecipe>> TREAT_BAKING_SERIALIZER =
            SERIALIZERS.register("treat_baking", TreatBakingRecipe.Serializer::new);
}
