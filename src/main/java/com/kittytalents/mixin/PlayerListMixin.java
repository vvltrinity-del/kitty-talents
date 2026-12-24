package com.kittytalents.mixin;

import com.kittytalents.loader.common.MinecraftForge;
import com.kittytalents.loader.event.entity.player.PlayerEvent;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
    @Inject(method = "placeNewPlayer", at = @At("TAIL"))
    private void kt$loggedIn(Connection connection, ServerPlayer player, CallbackInfo ci) {
        MinecraftForge.EVENT_BUS.fire(new PlayerEvent.PlayerLoggedInEvent(player));
    }

    /** Before the player is saved. */
    @Inject(method = "remove", at = @At("HEAD"))
    private void kt$loggedOut(ServerPlayer player, CallbackInfo ci) {
        MinecraftForge.EVENT_BUS.fire(new PlayerEvent.PlayerLoggedOutEvent(player));
    }
}
