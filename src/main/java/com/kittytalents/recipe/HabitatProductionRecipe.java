package com.kittytalents.recipe;

import com.kittytalents.entity.CatVariant;
import com.kittytalents.entity.ProductionTier;
import com.kittytalents.registry.ModRecipes;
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

import java.util.List;
import java.util.Optional;

/**
 * Data-driven recipe for the Kitty Production Habitat (type: "kittytalents:habitat_production").
 */
public class HabitatProductionRecipe implements Recipe<RecipeInput> {
    public record WeightedOutput(ItemStack stack, float chance) {
        static final Codec<WeightedOutput> CODEC = RecordCodecBuilder.create(i -> i.group(
                KittyRecipeCodecs.STACK.forGetter(WeightedOutput::stack),
                Codec.FLOAT.optionalFieldOf("chance", 1.0F).forGetter(WeightedOutput::chance)
        ).apply(i, WeightedOutput::new));
        static final StreamCodec<RegistryFriendlyByteBuf, WeightedOutput> STREAM_CODEC = StreamCodec.composite(
                ItemStack.STREAM_CODEC, WeightedOutput::stack, ByteBufCodecs.FLOAT, WeightedOutput::chance, WeightedOutput::new);
    }

    /** Every Habitat production recipe the level knows. */
    public static List<HabitatProductionRecipe> all(Level level) {
        return level.getRecipeManager().getAllRecipesFor(ModRecipes.HABITAT_PRODUCTION_TYPE.get()).stream()
                .map(RecipeHolder::value).toList();
    }

    private final String tierId;
    private final String variantId;
    private final Ingredient catalyst;
    private final int duration;
    private final List<WeightedOutput> outputs;

    public HabitatProductionRecipe(String tierId, String variantId,
                                   Ingredient catalyst, int duration, List<WeightedOutput> outputs) {
        this.tierId = tierId != null ? tierId : "";
        this.variantId = variantId != null ? variantId : "";
        this.catalyst = catalyst != null ? catalyst : Ingredient.EMPTY;
        this.duration = Math.max(20, duration);
        this.outputs = outputs;
    }

    public String getTierId() { return tierId; }
    public String getVariantId() { return variantId; }
    public Ingredient getCatalyst() { return catalyst; }
    public int getDuration() { return duration; }
    public List<WeightedOutput> getOutputs() { return outputs; }

    public boolean matchesWorker(ProductionTier tier, CatVariant variant, ItemStack catalystStack) {
        if (!tierId.isEmpty() && (tier == null || !tier.getId().equalsIgnoreCase(tierId))) {
            return false;
        }
        if (!variantId.isEmpty() && (variant == null || !variant.getId().equalsIgnoreCase(variantId))) {
            return false;
        }
        if (!catalyst.isEmpty() && !catalyst.test(catalystStack)) {
            return false;
        }
        return true;
    }

    @Override
    public boolean matches(RecipeInput container, Level level) {
        return true;
    }

    @Override
    public ItemStack assemble(RecipeInput container, HolderLookup.Provider registries) {
        return getResultItem(registries).copy();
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
        return outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0).stack();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.HABITAT_PRODUCTION_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.HABITAT_PRODUCTION_TYPE.get();
    }

    public static class Serializer implements RecipeSerializer<HabitatProductionRecipe> {
        private static final MapCodec<HabitatProductionRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.optionalFieldOf("tier", "").forGetter(r -> r.tierId),
                Codec.STRING.optionalFieldOf("variant", "").forGetter(r -> r.variantId),
                Ingredient.CODEC.optionalFieldOf("catalyst", Ingredient.EMPTY).forGetter(r -> r.catalyst),
                Codec.INT.optionalFieldOf("duration").forGetter(r -> Optional.of(r.duration)),
                // 5.1.1: "ticks" works too (datapacks written after the built-in recipe's old spelling).
                Codec.INT.optionalFieldOf("ticks").forGetter(r -> Optional.empty()),
                WeightedOutput.CODEC.listOf().optionalFieldOf("outputs", List.of()).forGetter(r -> r.outputs)
        ).apply(i, (tier, variant, catalyst, duration, ticks, outputs) ->
                new HabitatProductionRecipe(tier, variant, catalyst, duration.or(() -> ticks).orElse(160), outputs)));
        private static final StreamCodec<RegistryFriendlyByteBuf, HabitatProductionRecipe> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, r -> r.tierId,
                ByteBufCodecs.STRING_UTF8, r -> r.variantId,
                Ingredient.CONTENTS_STREAM_CODEC, r -> r.catalyst,
                ByteBufCodecs.VAR_INT, r -> r.duration,
                WeightedOutput.STREAM_CODEC.apply(ByteBufCodecs.list()), r -> r.outputs,
                HabitatProductionRecipe::new);

        @Override
        public MapCodec<HabitatProductionRecipe> codec() { return CODEC; }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, HabitatProductionRecipe> streamCodec() { return STREAM_CODEC; }
    }
}
