package com.kittytalents.test;

import com.kittytalents.KittyTalents;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import com.kittytalents.loader.neoforge.gametest.GameTestHolder;
import com.kittytalents.loader.neoforge.gametest.PrefixGameTestTemplate;

/**
 * 6.1: armor enchantments work on cats (they used to do nothing), and worn gear is counted once (armor used to be
 * added both as a vanilla attribute modifier and again in updateAttributes).
 */
@GameTestHolder(KittyTalents.MODID)
@PrefixGameTestTemplate(false)
public class KittyEnchantGameTests {

    private static TalentedCat cat(GameTestHelper h, BlockPos pos) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), pos);
        c.setNoAi(true);
        return c;
    }

    private static Mob zombie(GameTestHelper h, BlockPos pos) {
        Mob z = h.spawn(EntityType.ZOMBIE, pos);
        z.setNoAi(true);
        return z;
    }

    private static ItemStack enchanted(net.minecraft.world.item.Item item, net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> ench, int level) {
        ItemStack s = new ItemStack(item);
        return com.kittytalents.util.Enchants.enchant(com.kittytalents.loader.neoforge.server.ServerLifecycleHooks.getCurrentServer().registryAccess(), s, ench, level);
    }

    /** Worn armor and a held sword reach the attributes through vanilla's modifiers, exactly once. */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void testGearIsCountedOnce(GameTestHelper h) {
        TalentedCat c = cat(h, new BlockPos(2, 2, 2));
        c.updateAttributes();
        double armor = c.getAttributeValue(Attributes.ARMOR);
        double dmg = c.getAttributeValue(Attributes.ATTACK_DAMAGE);
        c.setArmorSlotItem(2, new ItemStack(Items.IRON_CHESTPLATE)); // 6 armor
        c.setEquippedWeapon(new ItemStack(Items.IRON_SWORD)); // +5 attack damage
        h.runAfterDelay(5, () -> {
            double a = c.getAttributeValue(Attributes.ARMOR);
            double d = c.getAttributeValue(Attributes.ATTACK_DAMAGE);
            h.assertTrue(Math.abs(a - armor - 6.0D) < 1e-6, "Iron chestplate should add 6 armor once: " + armor + " -> " + a);
            h.assertTrue(Math.abs(d - dmg - 5.0D) < 1e-6, "Iron sword should add 5 attack damage once: " + dmg + " -> " + d);
            h.succeed();
        });
    }

    /** Protection IV on all four pieces: the cat takes less than with the same armor unenchanted. */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void testProtectionReducesDamage(GameTestHelper h) {
        TalentedCat plain = cat(h, new BlockPos(1, 2, 1));
        TalentedCat prot = cat(h, new BlockPos(5, 2, 5));
        net.minecraft.world.item.Item[] iron = { Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS };
        for (int slot = 1; slot <= 4; slot++) {
            plain.setArmorSlotItem(slot, new ItemStack(iron[slot - 1]));
            prot.setArmorSlotItem(slot, enchanted(iron[slot - 1], Enchantments.PROTECTION, 4));
        }
        Mob z = zombie(h, new BlockPos(3, 2, 3));
        h.runAfterDelay(5, () -> {
            plain.setHealth(plain.getMaxHealth());
            prot.setHealth(prot.getMaxHealth());
            plain.hurt(plain.damageSources().mobAttack(z), 10.0F);
            prot.hurt(prot.damageSources().mobAttack(z), 10.0F);
            float lostPlain = plain.getMaxHealth() - plain.getHealth();
            float lostProt = prot.getMaxHealth() - prot.getHealth();
            h.assertTrue(lostPlain > 0.0F, "the plain cat should take damage");
            // Protection IV x4 = 16 EPF = 64% less after armor.
            h.assertTrue(lostProt < lostPlain * 0.5F, "Protection IV should cut damage by 64%: plain lost " + lostPlain + ", protected lost " + lostProt);
            h.succeed();
        });
    }

    /** Thorns on the cat's chestplate hurts a mob that hits it. Level 10 so the 15%/level roll always succeeds. */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void testThornsHurtsAttacker(GameTestHelper h) {
        TalentedCat c = cat(h, new BlockPos(2, 2, 2));
        c.setArmorSlotItem(2, enchanted(Items.IRON_CHESTPLATE, Enchantments.THORNS, 10));
        Mob z = zombie(h, new BlockPos(3, 2, 2));
        h.runAfterDelay(5, () -> {
            float before = z.getHealth();
            z.doHurtTarget(c);
            h.assertTrue(z.getHealth() < before, "Thorns should hurt the attacker: " + before + " -> " + z.getHealth());
            h.succeed();
        });
    }
}
