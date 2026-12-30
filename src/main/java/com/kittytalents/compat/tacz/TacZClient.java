package com.kittytalents.compat.tacz;

import com.kittytalents.client.twine.ClientTwineState;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;

/** The parts that need client classes. Only loaded on a client with TaCZ. */
final class TacZClient {
    private TacZClient() {}

    static boolean isAsleep(Player player) {
        return player == Minecraft.getInstance().player && ClientTwineState.isTwined();
    }

    static void lower(Player player) {
        if (!(player instanceof LocalPlayer local)) return;
        IClientPlayerGunOperator hands = IClientPlayerGunOperator.fromLocalPlayer(local);
        if (hands.isAim()) hands.aim(false);
    }
}
