package com.kittytalents.mixin.client;

import com.kittytalents.loader.neoforge.client.event.MovementInputUpdateEvent;
import com.kittytalents.loader.neoforge.common.NeoForge;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @Shadow
    public Input input;

    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/Input;tick(ZF)V", shift = At.Shift.AFTER))
    private void kt$movement(CallbackInfo ci) {
        NeoForge.EVENT_BUS.post(new MovementInputUpdateEvent((LocalPlayer) (Object) this, input));
    }
}
