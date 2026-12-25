package com.kittytalents.mixin.client;

import com.kittytalents.client.twine.TwineInput;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void kt$onStartAttack(CallbackInfoReturnable<Boolean> cir) {
        if (TwineInput.onClickKey()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void kt$onStartUseItem(CallbackInfo ci) {
        if (TwineInput.onClickKey()) {
            ci.cancel();
        }
    }

    @Inject(method = "pickBlockOrEntity", at = @At("HEAD"), cancellable = true)
    private void kt$onPickBlock(CallbackInfo ci) {
        if (TwineInput.onClickKey()) {
            ci.cancel();
        }
    }
}
