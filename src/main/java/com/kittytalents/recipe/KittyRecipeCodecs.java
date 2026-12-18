package com.kittytalents.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;

/**
 * Codecs that read the mod's existing recipe JSON. Result stacks keep the 1.20.1 shape ({"item": ..., "count": ...});
 * 26.x's own ItemStack codec wants "id" instead, and accepting both keeps old datapacks working.
 */
public final class KittyRecipeCodecs {
    private KittyRecipeCodecs() {}

    private record Stack(Item item, int count) {
        ItemStackTemplate toTemplate() { return new ItemStackTemplate(item, count); }
    }

    private static final Codec<Stack> ITEM_FIELD = RecordCodecBuilder.create(i -> i.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Stack::item),
            Codec.intRange(1, 99).optionalFieldOf("count", 1).forGetter(Stack::count)
    ).apply(i, Stack::new));

    private static final Codec<Stack> ID_FIELD = RecordCodecBuilder.create(i -> i.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("id").forGetter(Stack::item),
            Codec.intRange(1, 99).optionalFieldOf("count", 1).forGetter(Stack::count)
    ).apply(i, Stack::new));

    /** {"item": "ns:id", "count": n} or {"id": "ns:id", "count": n}. */
    public static final Codec<ItemStackTemplate> RESULT = Codec.withAlternative(ITEM_FIELD, ID_FIELD)
            .xmap(Stack::toTemplate, t -> new Stack(t.item().value(), t.count()));
}
