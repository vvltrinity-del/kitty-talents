package com.kittytalents.loader.neoforge.client;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;

public final class ClientHooks {
    private ClientHooks() {}

    /** Fabric has no per-item armor texture hook, so this is always the material's own texture. */
    public static ResourceLocation getArmorTexture(Entity entity, ItemStack stack, ArmorMaterial.Layer layer, boolean inner, EquipmentSlot slot) {
        return layer.texture(inner);
    }
}
