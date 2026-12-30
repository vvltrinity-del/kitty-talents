package com.kittytalents.core;

import com.kittytalents.entity.TalentedCat;
import com.kittytalents.talent.Talents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiFunction;

/**
 * Paw Retriever as a loot pet (6.1.4): what your side kills is marked, and the cat snatches it up on its own while you
 * keep fighting. One stack at a time; mastered, everything one mob dropped in a single grab. Things you carry already go
 * to you first, the rest into the kitty pack.
 */
public final class LootPaws {
    private static final String OWNER = "kittytalents.loot.", MOB = "kittytalents.mob.";

    /** Backpacks of other mods: takes the player and a stack, puts away what matches there, returns the rest. */
    public static final List<BiFunction<Player, ItemStack, ItemStack>> OWNER_STORAGES = new CopyOnWriteArrayList<>();

    private LootPaws() {}

    /** Called with the final drops, so what Looting and Hunter Cat added counts too. */
    public static void mark(LivingEntity victim, Entity killer, Collection<ItemEntity> drops) {
        if (drops.isEmpty() || victim instanceof Player || victim instanceof TamableAnimal pet && pet.isTame()) return;
        UUID owner = killer instanceof TalentedCat c ? c.getOwnerUUID() : killer instanceof Player p ? p.getUUID() : null;
        if (owner == null || victim.level().getEntitiesOfClass(TalentedCat.class, victim.getBoundingBox().inflate(24.0D),
                c -> owner.equals(c.getOwnerUUID()) && c.getTalentLevel(Talents.PAW_RETRIEVER) > 0).isEmpty()) return;
        for (ItemEntity item : drops) {
            item.addTag(OWNER + owner);
            item.addTag(MOB + victim.getUUID());
        }
    }

    public static boolean isLoot(ItemEntity item) {
        return tag(item, OWNER) != null;
    }

    private static String tag(ItemEntity item, String prefix) {
        for (String t : item.entityTags()) if (t.startsWith(prefix)) return t;
        return null;
    }

    /** One grab. @return how many stacks it took */
    public static int grab(TalentedCat cat, double reach, boolean wholeMob) {
        if (cat.getOwnerUUID() == null || cat.isIncapacitated() || cat.isOrderedToSit() || cat.isSleeping()) return 0;
        String mine = OWNER + cat.getOwnerUUID();
        List<ItemEntity> loot = cat.level().getEntitiesOfClass(ItemEntity.class, cat.getBoundingBox().inflate(reach),
                i -> i.isAlive() && !i.hasPickUpDelay() && i.entityTags().contains(mine));
        if (loot.isEmpty()) return 0;
        loot.sort(Comparator.comparingDouble(cat::distanceToSqr));
        String mob = tag(loot.get(0), MOB);
        int got = 0;
        for (ItemEntity item : loot) {
            if (got > 0 && !(wholeMob && mob != null && item.entityTags().contains(mob))) continue;
            if (take(cat, item)) got++;
            else item.removeTag(mine); // no room: it's the player's problem now, don't try again twice a second forever
        }
        if (got > 0) cat.playSound(SoundEvents.ITEM_PICKUP, 0.4F, 1.4F);
        return got;
    }

    /** Puts an item on the ground away, as far as there is room. @return true if any of it was taken */
    public static boolean take(TalentedCat cat, ItemEntity item) {
        ItemStack stack = item.getItem();
        int count = stack.getCount();
        ItemStack left = stow(cat, stack);
        if (left.getCount() == count) return false;
        cat.take(item, count - left.getCount());
        if (left.isEmpty()) item.discard();
        else item.setItem(left);
        return true;
    }

    /** The owner's matching stacks, then their backpack, then the kitty pack. @return what is left */
    public static ItemStack stow(TalentedCat cat, ItemStack stack) {
        ItemStack left = stack.copy();
        if (cat.getOwner() instanceof Player owner && owner.isAlive() && owner.level() == cat.level() && cat.distanceToSqr(owner) < 32.0D * 32.0D) {
            var inv = owner.getInventory();
            boolean known = false;
            for (int i = 0; i < 36 && !left.isEmpty(); i++) {
                ItemStack there = inv.getItem(i);
                if (there.isEmpty() || !ItemStack.isSameItemSameComponents(there, left)) continue;
                known = true;
                int moved = Math.min(left.getCount(), there.getMaxStackSize() - there.getCount());
                if (moved <= 0) continue;
                there.grow(moved);
                left.shrink(moved);
            }
            int free = known && !left.isEmpty() ? inv.getFreeSlot() : -1;
            if (free >= 0) {
                inv.setItem(free, left);
                left = ItemStack.EMPTY;
            }
            inv.setChanged();
            for (var storage : OWNER_STORAGES) if (!left.isEmpty()) left = storage.apply(owner, left);
        }
        return left.isEmpty() ? left : cat.addToOpenPack(left);
    }
}
