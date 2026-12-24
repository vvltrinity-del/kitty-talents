package com.kittytalents.loader.common.crafting;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSyntaxException;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class CraftingHelper {
    private CraftingHelper() {}

    /** A recipe's stack: {@code item}, {@code count} and, unlike vanilla, {@code nbt}. */
    public static ItemStack getItemStack(JsonObject json, boolean readNBT, boolean disallowsAirInRecipe) {
        String name = GsonHelper.getAsString(json, "item");
        ResourceLocation id = ResourceLocation.tryParse(name);
        Item item = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item == null) throw new JsonSyntaxException("Unknown item '" + name + "'");
        if (disallowsAirInRecipe && item == Items.AIR) throw new JsonSyntaxException("Invalid item: " + name);
        ItemStack stack = new ItemStack(item, GsonHelper.getAsInt(json, "count", 1));
        if (readNBT && json.has("nbt")) {
            var nbt = json.get("nbt");
            try {
                stack.setTag(TagParser.parseTag(nbt.isJsonObject() ? nbt.toString() : GsonHelper.convertToString(nbt, "nbt")));
            } catch (CommandSyntaxException e) {
                throw new JsonParseException("Invalid NBT for " + name, e);
            }
        }
        return stack;
    }
}
