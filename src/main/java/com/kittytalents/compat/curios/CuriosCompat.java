package com.kittytalents.compat.curios;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Optional Curios API integration.
 * Allows Kitty Whistle, Tracker, Feline Locator Orb, Treat Bag, and Work Clipboard
 * to be equipped in Curios charm/belt slots and discovered hands-free.
 */
public class CuriosCompat {
    private static Boolean loaded = null;

    public static boolean isLoaded() {
        if (loaded == null) {
            loaded = com.kittytalents.platform.Platform.isModLoaded("curios");
        }
        return loaded;
    }

    public static void init() {
        isLoaded();
    }

    public static ItemStack findEquippedCurio(Player player, Item item) {
        if (!isLoaded() || player == null || item == null) return ItemStack.EMPTY;
        // Minecraft 26.3 build: Curios slots are not read yet (no 26.3 Curios API was available to build against).
        return ItemStack.EMPTY;
    }

    /** Client: opens the Curios screen; nothing to open on 26.3 yet. */
    public static void openScreen() {
    }
}
