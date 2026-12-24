package com.kittytalents.loader.registries;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** The game's registries under Forge's names. */
public final class ForgeRegistries {
    private ForgeRegistries() {}

    public record Reg<T>(Registry<T> vanilla) {
        public T getValue(ResourceLocation id) { return vanilla.get(id); }
        public ResourceLocation getKey(T value) { return vanilla.getKey(value); }
    }

    public static final Reg<Item> ITEMS = new Reg<>(BuiltInRegistries.ITEM);
    public static final Reg<Block> BLOCKS = new Reg<>(BuiltInRegistries.BLOCK);
    public static final Reg<EntityType<?>> ENTITY_TYPES = new Reg<>(BuiltInRegistries.ENTITY_TYPE);
    public static final Reg<BlockEntityType<?>> BLOCK_ENTITY_TYPES = new Reg<>(BuiltInRegistries.BLOCK_ENTITY_TYPE);
    public static final Reg<MenuType<?>> MENU_TYPES = new Reg<>(BuiltInRegistries.MENU);
    public static final Reg<RecipeSerializer<?>> RECIPE_SERIALIZERS = new Reg<>(BuiltInRegistries.RECIPE_SERIALIZER);
    public static final Reg<RecipeType<?>> RECIPE_TYPES = new Reg<>(BuiltInRegistries.RECIPE_TYPE);
    public static final Reg<SoundEvent> SOUND_EVENTS = new Reg<>(BuiltInRegistries.SOUND_EVENT);
    public static final Reg<Attribute> ATTRIBUTES = new Reg<>(BuiltInRegistries.ATTRIBUTE);
}
