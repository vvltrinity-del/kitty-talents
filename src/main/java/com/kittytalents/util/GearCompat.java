package com.kittytalents.util;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * Gear checks that used ArmorItem / SwordItem / DiggerItem in 1.20.1. Minecraft 26.x describes gear with item tags
 * and data components instead, so these work for any mod's armor and tools too.
 */
public final class GearCompat {
    private GearCompat() {}

    /** The cat's armor slot for this item: 1 head, 2 chest, 3 legs, 4 feet, or 0 if it is not armor. */
    public static int armorSlot(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.is(ItemTags.HEAD_ARMOR)) return 1;
        if (stack.is(ItemTags.CHEST_ARMOR)) return 2;
        if (stack.is(ItemTags.LEG_ARMOR)) return 3;
        if (stack.is(ItemTags.FOOT_ARMOR)) return 4;
        return 0;
    }

    public static boolean isArmor(ItemStack stack) { return armorSlot(stack) > 0; }

    public static EquipmentSlot equipmentSlot(int catArmorSlot) {
        return switch (catArmorSlot) {
            case 1 -> EquipmentSlot.HEAD;
            case 2 -> EquipmentSlot.CHEST;
            case 3 -> EquipmentSlot.LEGS;
            default -> EquipmentSlot.FEET;
        };
    }

    /** Armor points the item gives when worn in its own slot. */
    public static double armor(ItemStack stack) {
        int slot = armorSlot(stack);
        if (slot == 0) return 0;
        return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
                .compute(Attributes.ARMOR, 0.0D, equipmentSlot(slot));
    }

    public static double toughness(ItemStack stack) {
        int slot = armorSlot(stack);
        if (slot == 0) return 0;
        return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
                .compute(Attributes.ARMOR_TOUGHNESS, 0.0D, equipmentSlot(slot));
    }

    /** Anything a cat fights with by the blade: spears count. */
    public static boolean isSword(ItemStack stack) { return stack.is(ItemTags.SWORDS) || isSpear(stack); }

    public static boolean isSpear(ItemStack stack) { return stack.is(ItemTags.SPEARS); }

    /** Pickaxe, axe, shovel or hoe (what DiggerItem covered). */
    public static boolean isDigger(ItemStack stack) {
        return stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.AXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES);
    }

    /** Diamond gear (repaired with diamonds), standing in for 1.20.1's Tiers.DIAMOND / ArmorMaterials.DIAMOND. */
    public static boolean isDiamondTier(ItemStack stack) { return repairedWith(stack, net.minecraft.world.item.Items.DIAMOND); }

    /** Netherite gear (repaired with netherite ingots). */
    public static boolean isNetheriteTier(ItemStack stack) { return repairedWith(stack, net.minecraft.world.item.Items.NETHERITE_INGOT); }

    private static boolean repairedWith(ItemStack stack, net.minecraft.world.item.Item material) {
        var rep = stack.get(DataComponents.REPAIRABLE);
        return rep != null && rep.isValidRepairItem(new ItemStack(material));
    }

    /** Attack damage the item adds in the main hand (what SwordItem/DiggerItem#getDamage gave). */
    public static double attackDamage(ItemStack stack) {
        return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
                .compute(Attributes.ATTACK_DAMAGE, 0.0D, EquipmentSlot.MAINHAND);
    }

    /**
     * Wears an item the cat carries outside vanilla's equipment slots. Server only; {@code onBreak} runs when it breaks
     * (clear the cat's slot there). Unbreakable and creative-style items are left alone by vanilla.
     */
    public static void damage(LivingEntity owner, ItemStack stack, int amount, Runnable onBreak) {
        if (stack.isEmpty() || !(owner.level() instanceof ServerLevel sl)) return;
        stack.hurtAndBreak(amount, sl, null, item -> onBreak.run());
    }
}
