package com.kittytalents.util;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.jspecify.annotations.Nullable;

/** Small helpers that replaced Forge APIs removed after 1.20.1 (DistExecutor, ForgeHooks#getBurnTime). */
public final class Sided {
    private Sided() {}

    /**
     * Runs client-only code when this is a client. The lambda body is only linked when it runs, so client classes it
     * mentions are never loaded on a dedicated server.
     */
    public static void client(Runnable clientCode) {
        if (FMLEnvironment.dist == Dist.CLIENT) clientCode.run();
    }

    /** A sound only this player hears (1.20.1's Player#playNotifySound). Server side; ignored for other players. */
    public static void notifySound(net.minecraft.world.entity.player.Player player, net.minecraft.sounds.SoundEvent sound,
                                   net.minecraft.sounds.SoundSource source, float volume, float pitch) {
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                    net.minecraft.core.Holder.direct(sound), source, sp.getX(), sp.getY(), sp.getZ(), volume, pitch, sp.getRandom().nextLong()));
        }
    }

    /** Furnace fuel time of a stack in ticks (0 = not a fuel). */
    public static int burnTime(ItemStack stack, @Nullable Object unused) {
        if (stack.isEmpty()) return 0;
        int own = stack.getBurnTime(null); // -1: the item leaves it to vanilla
        if (own >= 0) return own;
        var fuel = stack.get(net.minecraft.core.component.DataComponents.COOKING_FUEL);
        if (fuel == null) return 0;
        // 26.3 fuel times can be data-driven references that need a furnace's loot context; those count as one item (200).
        return fuel.burnTime() instanceof net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt.Constant c
                ? Math.max(0, c.value()) : 200;
    }
}
