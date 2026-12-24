package com.kittytalents.loader.neoforge.client.extensions.common;

import net.minecraft.tags.ItemTags;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;

/** Armor colours the way vanilla works them out: the dye on dyeable layers, white on the others. */
public final class IClientItemExtensions {
    private static final IClientItemExtensions VANILLA = new IClientItemExtensions();

    private IClientItemExtensions() {}

    public static IClientItemExtensions of(ItemStack stack) { return VANILLA; }

    public int getArmorLayerTintColor(ItemStack stack, LivingEntity entity, ArmorMaterial.Layer layer, int index, int dye) {
        return layer.dyeable() ? dye : -1;
    }

    public int getDefaultDyeColor(ItemStack stack) {
        return stack.is(ItemTags.DYEABLE) ? FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(stack, DyedItemColor.LEATHER_COLOR)) : -1;
    }
}
