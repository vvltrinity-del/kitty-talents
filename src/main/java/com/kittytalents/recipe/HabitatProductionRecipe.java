package com.kittytalents.recipe;

import com.kittytalents.entity.CatVariant;
import com.kittytalents.entity.ProductionTier;
import com.kittytalents.registry.ModRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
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

import java.util.List;
import java.util.Optional;

/**
 * Data-driven recipe for the Kitty Production Habitat (type: "kittytalents:habitat_production").
 * JSON: optional "tier", "variant", "catalyst" (an ingredient), "duration" (ticks, default 160) and "outputs"
 * ([{"item", "count", "chance"}]). Recipes are server-side only in 26.x.
 */
public class HabitatProductionRecipe implements Recipe<KittyRecipeInput> {
    public record WeightedOutput(ItemStackTemplate template, float chance) {
        /** A new stack of this output. */
        public ItemStack stack() { return template.create(); }

        static final Codec<WeightedOutput> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(o -> o.template().item().value()),
                Codec.intRange(1, 99).optionalFieldOf("count", 1).forGetter(o -> o.template().count()),
                Codec.FLOAT.optionalFieldOf("chance", 1.0F).forGetter(WeightedOutput::chance)
        ).apply(i, (item, count, chance) -> new WeightedOutput(new ItemStackTemplate(item, count), chance)));

        static final StreamCodec<RegistryFriendlyByteBuf, WeightedOutput> STREAM_CODEC = StreamCodec.composite(
                ItemStackTemplate.STREAM_CODEC, WeightedOutput::template, ByteBufCodecs.FLOAT, WeightedOutput::chance, WeightedOutput::new);
    }

    private final String tierId;
    private final String variantId;
    private final Optional<Ingredient> catalyst;
    private final int duration;
    private final List<WeightedOutput> outputs;

    public HabitatProductionRecipe(String tierId, String variantId, Optional<Ingredient> catalyst, int duration, List<WeightedOutput> outputs) {
        this.tierId = tierId != null ? tierId : "";
        this.variantId = variantId != null ? variantId : "";
        this.catalyst = catalyst;
        this.duration = Math.max(20, duration);
        this.outputs = List.copyOf(outputs);
    }

    public String getTierId() { return tierId; }
    public String getVariantId() { return variantId; }
    public Optional<Ingredient> getCatalyst() { return catalyst; }
    public int getDuration() { return duration; }
    public List<WeightedOutput> getOutputs() { return outputs; }

    public boolean matchesWorker(ProductionTier tier, CatVariant variant, ItemStack catalystStack) {
        if (!tierId.isEmpty() && (tier == null || !tier.getId().equalsIgnoreCase(tierId))) return false;
        if (!variantId.isEmpty() && (variant == null || !variant.getId().equalsIgnoreCase(variantId))) return false;
        return catalyst.isEmpty() || catalyst.get().test(catalystStack);
    }

    @Override
    public boolean matches(KittyRecipeInput input, Level level) {
        return true;
    }

    @Override
    public ItemStack assemble(KittyRecipeInput input) {
        return outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0).stack().copy();
    }

    @Override public boolean showNotification() { return false; }
    @Override public String group() { return ""; }
    @Override public PlacementInfo placementInfo() { return PlacementInfo.NOT_PLACEABLE; }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.CRAFTING_MISC; }
    @Override public boolean isSpecial() { return true; }

    @Override
    public RecipeSerializer<HabitatProductionRecipe> getSerializer() {
        return ModRecipes.HABITAT_PRODUCTION_SERIALIZER.get();
    }

    @Override
    public RecipeType<HabitatProductionRecipe> getType() {
        return ModRecipes.HABITAT_PRODUCTION_TYPE.get();
    }

    public static final MapCodec<HabitatProductionRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.optionalFieldOf("tier", "").forGetter(HabitatProductionRecipe::getTierId),
            Codec.STRING.optionalFieldOf("variant", "").forGetter(HabitatProductionRecipe::getVariantId),
            Ingredient.CODEC.optionalFieldOf("catalyst").forGetter(HabitatProductionRecipe::getCatalyst),
            Codec.INT.optionalFieldOf("duration").forGetter(r -> Optional.of(r.getDuration())),
            Codec.INT.optionalFieldOf("ticks").forGetter(r -> Optional.empty()),
            WeightedOutput.CODEC.listOf().optionalFieldOf("outputs", List.of()).forGetter(HabitatProductionRecipe::getOutputs)
    ).apply(i, (tier, variant, catalyst, duration, ticks, outputs) ->
            new HabitatProductionRecipe(tier, variant, catalyst, duration.or(() -> ticks).orElse(160), outputs)));

    public static final StreamCodec<RegistryFriendlyByteBuf, HabitatProductionRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, HabitatProductionRecipe::getTierId,
            ByteBufCodecs.STRING_UTF8, HabitatProductionRecipe::getVariantId,
            Ingredient.OPTIONAL_CONTENTS_STREAM_CODEC, HabitatProductionRecipe::getCatalyst,
            ByteBufCodecs.VAR_INT, HabitatProductionRecipe::getDuration,
            WeightedOutput.STREAM_CODEC.apply(ByteBufCodecs.list()), HabitatProductionRecipe::getOutputs,
            HabitatProductionRecipe::new);

    public static RecipeSerializer<HabitatProductionRecipe> serializer() {
        return new RecipeSerializer<>(CODEC, STREAM_CODEC);
    }
}
