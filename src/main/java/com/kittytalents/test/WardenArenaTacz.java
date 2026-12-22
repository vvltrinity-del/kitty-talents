package com.kittytalents.test;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** TaCZ-only helpers for {@link KittyWardenArenaGameTests}. Only touched after TacZCompat.isLoaded(). */
final class WardenArenaTacz {
    private WardenArenaTacz() {}

    static ItemStack ammo(String id, int count) {
        return com.tacz.guns.api.item.builder.AmmoItemBuilder.create()
                .setId(ResourceLocation.fromNamespaceAndPath("tacz", id)).setCount(count).build();
    }
}
