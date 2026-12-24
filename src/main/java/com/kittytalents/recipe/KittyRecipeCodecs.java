package com.kittytalents.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.ItemStack;
import com.kittytalents.loader.neoforge.common.util.NeoForgeExtraCodecs;

/** Codecs that read the mod's recipe JSON, in the 1.20.1 shape too, so existing datapacks keep working. */
final class KittyRecipeCodecs {
    private KittyRecipeCodecs() {}

    /** {"id": "ns:item", "count": n, "components": {...}}; "item" (1.20.1) works in place of "id". */
    static final MapCodec<ItemStack> STACK = RecordCodecBuilder.mapCodec(i -> i.group(
            NeoForgeExtraCodecs.aliasedFieldOf(ItemStack.ITEM_NON_AIR_CODEC, "id", "item").forGetter(ItemStack::getItemHolder),
            Codec.intRange(1, 99).optionalFieldOf("count", 1).forGetter(ItemStack::getCount),
            DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(ItemStack::getComponentsPatch)
    ).apply(i, ItemStack::new));
}
