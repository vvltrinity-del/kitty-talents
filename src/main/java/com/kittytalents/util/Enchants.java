package com.kittytalents.util;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** Enchantment levels by key. Enchantments are data-driven since 1.21, so a registry lookup is needed. */
public final class Enchants {
    private Enchants() {}

    /** Adds an enchantment to the stack (any level, like {@link ItemStack#enchant}). */
    public static ItemStack enchant(HolderLookup.Provider registries, ItemStack stack, ResourceKey<Enchantment> key, int level) {
        stack.enchant(registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key), level);
        return stack;
    }

    public static int level(HolderLookup.Provider registries, ResourceKey<Enchantment> key, ItemStack stack) {
        if (stack.isEmpty()) return 0;
        return registries.lookupOrThrow(Registries.ENCHANTMENT).get(key)
                .map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, stack)).orElse(0);
    }
}
