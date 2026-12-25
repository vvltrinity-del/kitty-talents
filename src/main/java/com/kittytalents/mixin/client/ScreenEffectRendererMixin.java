package com.kittytalents.mixin.client;

import com.kittytalents.client.twine.TwineInput;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {
    @Inject(method = {"submitWater", "submitFire", "submitBlockSprite"}, at = @At("HEAD"), cancellable = true)
    private static void kt$overlay(CallbackInfo ci) {
        if (TwineInput.hidesOverlays()) ci.cancel();
    }
}
