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
        return stack.isEmpty() ? 0 : stack.getBurnTime(null);
    }
}
