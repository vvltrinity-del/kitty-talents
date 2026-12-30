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

    /** Asks TaCZ, the way it does before a shot, whether this shooter may fire. */
    static boolean mayShoot(net.minecraft.world.entity.LivingEntity shooter, ItemStack gun) {
        var event = new com.tacz.guns.api.event.common.GunShootEvent(shooter, gun, cn.sh1rocu.tacz.api.LogicalSide.SERVER);
        com.tacz.guns.api.event.common.GunShootEvent.CALLBACK.invoker().post(event);
        return !event.isCanceled();
    }
}
