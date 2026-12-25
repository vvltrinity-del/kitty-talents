package com.kittytalents.util;

import net.minecraft.world.item.ItemStack;

/** Small helpers that replaced Forge APIs removed after 1.20.1 (DistExecutor, ForgeHooks#getBurnTime). */
public final class Sided {
    private Sided() {}

    /**
     * Runs client-only code when this is a client. The lambda body is only linked when it runs, so client classes it
     * mentions are never loaded on a dedicated server.
     */
    public static void client(Runnable clientCode) {
        if (com.kittytalents.platform.Platform.isClient()) clientCode.run();
    }

    /** A sound only this player hears (1.20.1's Player#playNotifySound). Server side; ignored for other players. */
    public static void notifySound(net.minecraft.world.entity.player.Player player, net.minecraft.sounds.SoundEvent sound,
                                   net.minecraft.sounds.SoundSource source, float volume, float pitch) {
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                    net.minecraft.core.Holder.direct(sound), source, sp.getX(), sp.getY(), sp.getZ(), volume, pitch, sp.getRandom().nextLong()));
        }
    }

    /** Whether a furnace would burn this. How long is only known on the server: {@link #burnTime}. */
    public static boolean isFuel(ItemStack stack) {
        return !stack.isEmpty() && stack.has(net.minecraft.core.component.DataComponents.COOKING_FUEL);
    }

    /**
     * How many ticks a furnace here would burn this (0 = not a fuel): 20000 for a lava bucket, 1600 for coal. Since 26.3
     * these times are data that only a machine in a server level can look up.
     */
    public static int burnTime(ItemStack stack, net.minecraft.server.level.ServerLevel level, net.minecraft.world.level.block.entity.BlockEntity machine) {
        var fuel = stack.isEmpty() ? null : stack.get(net.minecraft.core.component.DataComponents.COOKING_FUEL);
        if (fuel == null) return 0;
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_STATE, machine.getBlockState())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY, machine)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(machine.getBlockPos()))
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.CONTAINER, (net.minecraft.world.Container) machine)
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CONTAINER_PROCESS);
        return Math.max(0, fuel.burnTime().get(new net.minecraft.world.level.storage.loot.LootContext.Builder(params).create(java.util.Optional.empty()), 0));
    }
}
