package com.kittytalents.compat.tacz;

import com.kittytalents.entity.TalentedCat;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Minecraft 26.3 build: TacZ has no 26.3 release, so every gun hook is inert. TacZCompat never calls this while TacZ is absent. */
final class TacZImpl {
    private TacZImpl() {}
    public static boolean isGun(ItemStack stack) { return false; }
    public static boolean isAmmo(ItemStack stack) { return false; }
    public static boolean isAttachment(ItemStack stack) { return false; }
    public static boolean isMatchingAmmo(ItemStack gun, ItemStack ammo) { return false; }
    public static int getAmmoCount(ItemStack gun) { return 0; }
    public static void setAmmoCount(ItemStack gun, int count) {}
    public static int getMaxAmmoCount(ItemStack gun) { return 0; }
    public static int getShootCooldownTicks(ItemStack gun) { return 20; }
    public static void onGunEquipped(TalentedCat cat, ItemStack gun) {}
    public static void ensureGunDrawn(TalentedCat cat) {}
    public static boolean isReloading(TalentedCat cat) { return false; }
    public static void setAiming(TalentedCat cat, boolean aiming) {}
    public static boolean triggerReload(TalentedCat cat, ItemStack gun) { return false; }
    public static boolean shootGunAtTarget(TalentedCat cat, LivingEntity target) { return false; }
    public static boolean shootGunTwined(TalentedCat cat, Player player) { return false; }
    public static boolean hasAmmoInCatInventories(TalentedCat cat, ItemStack gun) { return false; }
    public static boolean consumeOneAmmoFromCatInventories(TalentedCat cat, ItemStack gun) { return false; }
}
