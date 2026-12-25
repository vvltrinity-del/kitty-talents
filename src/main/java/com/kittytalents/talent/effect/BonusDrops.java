package com.kittytalents.talent.effect;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Extra loot from a cat's kill (Hunter Cat, Nekomata). Only real loot is doubled: never what the victim carried, or a
 * chested donkey, a player or a zombie with picked-up gear would duplicate items.
 */
public final class BonusDrops {
    private BonusDrops() {}

    /** Marks a bonus drop, so a second bonus doesn't copy the first one's. */
    private static final String TAG = "kt_bonus_drop";
    /** What each victim wore and held when it died; its slots are already empty when the drops are known. */
    private static final Map<LivingEntity, Set<Item>> WORN = new WeakHashMap<>();

    /** Call when a cat's victim dies, before its loot drops. */
    public static void remember(LivingEntity victim) {
        Set<Item> worn = new HashSet<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            var stack = victim.getItemBySlot(slot);
            if (!stack.isEmpty()) worn.add(stack.getItem());
        }
        WORN.put(victim, worn);
    }

    public static void add(LivingEntity victim, Collection<ItemEntity> drops) {
        if (victim instanceof Player || victim instanceof net.minecraft.world.entity.animal.equine.AbstractHorse
                || victim instanceof net.minecraft.world.entity.npc.InventoryCarrier
                || victim instanceof com.kittytalents.entity.TalentedCat) return;
        Set<Item> worn = WORN.getOrDefault(victim, Set.of());
        List<ItemEntity> extra = new ArrayList<>();
        for (ItemEntity drop : drops) {
            if (drop.entityTags().contains(TAG) || drop.getItem().is(Items.SADDLE) || worn.contains(drop.getItem().getItem())) continue;
            ItemEntity bonus = new ItemEntity(drop.level(), drop.getX(), drop.getY(), drop.getZ(), drop.getItem().copy());
            bonus.setDeltaMovement(drop.getDeltaMovement());
            bonus.addTag(TAG);
            extra.add(bonus);
        }
        drops.addAll(extra);
    }
}
