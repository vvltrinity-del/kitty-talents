package com.kittytalents.loader.client;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class ForgeHooksClient {
    private ForgeHooksClient() {}

    /** Fabric has no per-item armor texture hook, so this is always the material's own texture. */
    public static String getArmorTexture(Entity entity, ItemStack stack, String path, EquipmentSlot slot, String type) { return path; }
}
