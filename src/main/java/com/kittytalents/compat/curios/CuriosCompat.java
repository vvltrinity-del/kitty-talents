package com.kittytalents.compat.curios;

import net.minecraft.util.Tuple;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.kittytalents.loader.fml.ModList;

import java.util.List;
import java.util.Optional;

/**
 * Optional Trinkets integration (Fabric's counterpart to Curios).
 * Allows Kitty Whistle, Tracker, Feline Locator Orb, Treat Bag, and Work Clipboard
 * to be equipped in trinket slots and discovered hands-free.
 */
public class CuriosCompat {
    private static Boolean loaded = null;

    public static boolean isLoaded() {
        if (loaded == null) {
            loaded = ModList.get().isLoaded("trinkets");
        }
        return loaded;
    }

    public static void init() {
        isLoaded();
    }

    public static ItemStack findEquippedCurio(Player player, Item item) {
        if (!isLoaded() || player == null || item == null) return ItemStack.EMPTY;
        try {
            return Internal.findCurio(player, item);
        } catch (Throwable ignored) {
            return ItemStack.EMPTY;
        }
    }

    /** Reflection: Trinkets' classes extend a library it brings along, which isn't on the compile classpath. */
    private static class Internal {
        static ItemStack findCurio(Player player, Item item) throws ReflectiveOperationException {
            Optional<?> worn = (Optional<?>) Class.forName("dev.emi.trinkets.api.TrinketsApi")
                    .getMethod("getTrinketComponent", LivingEntity.class).invoke(null, player);
            if (worn.isEmpty()) return ItemStack.EMPTY;
            List<?> found = (List<?>) Class.forName("dev.emi.trinkets.api.TrinketComponent").getMethod("getEquipped", Item.class).invoke(worn.get(), item);
            return found.isEmpty() ? ItemStack.EMPTY : (ItemStack) ((Tuple<?, ?>) found.get(0)).getB();
        }
    }
}
