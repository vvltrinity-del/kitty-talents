package com.kittytalents.mixin;

import com.kittytalents.loader.neoforge.common.NeoForge;
import com.kittytalents.loader.neoforge.event.entity.player.PlayerEvent;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerEntity.class)
public abstract class ServerEntityMixin {
    @Shadow
    @Final
    private Entity entity;

    /** After the client got the entity itself; Fabric's START_TRACKING comes before it, so packets naming it are lost. */
    @Inject(method = "addPairing", at = @At("TAIL"))
    private void kt$startTracking(ServerPlayer player, CallbackInfo ci) {
        NeoForge.EVENT_BUS.post(new PlayerEvent.StartTracking(player, this.entity));
    }
}
