package com.kittytalents.core;

import com.kittytalents.registry.ModGameRules;
import com.kittytalents.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.ItemStack;

/** The Cat Field Guide and a few treats, once per player, with the starter kit game rule on. */
public final class StarterKit {
    private StarterKit() {}

    /**
     * "Once" lives in the player's statistics. Dirty, but every loader has its own bloody idea of saving data on a player
     * and half of them lose it on death. Statistics survive dying, the End and a new loader, and nobody clears them.
     */
    public static boolean give(ServerPlayer player) {
        var guide = ModItems.CAT_FIELD_GUIDE.get();
        if (!ModGameRules.starterKit(player.level())) return false;
        if (player.getStats().getValue(Stats.ITEM_PICKED_UP.get(guide)) > 0 || player.getStats().getValue(Stats.ITEM_CRAFTED.get(guide)) > 0) return false;
        player.getStats().increment(player, Stats.ITEM_PICKED_UP.get(guide), 1);
        for (ItemStack stack : new ItemStack[]{new ItemStack(guide), new ItemStack(ModItems.CATNIP_TREAT.get(), 3)}) {
            if (!player.getInventory().add(stack) && !stack.isEmpty()) player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        return true;
    }
}
