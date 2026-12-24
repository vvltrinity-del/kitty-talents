package com.kittytalents.mixin.client;

import com.kittytalents.loader.common.MinecraftForge;
import com.kittytalents.loader.event.entity.EntityJoinLevelEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    @Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
    private void kt$join(int id, Entity entity, CallbackInfo ci) {
        if (MinecraftForge.EVENT_BUS.fire(new EntityJoinLevelEvent(entity, (ClientLevel) (Object) this, false)).isCanceled()) ci.cancel();
    }
}
