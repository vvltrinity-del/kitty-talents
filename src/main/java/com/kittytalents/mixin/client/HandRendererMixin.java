package com.kittytalents.mixin.client;

import com.kittytalents.client.twine.TwineMorph;
import net.minecraft.client.renderer.ItemInHandRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No player hand in the view while Twined. */
@Mixin(ItemInHandRenderer.class)
public abstract class HandRendererMixin {
    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void kt$hideHand(CallbackInfo ci) {
        if (TwineMorph.hidesHand()) ci.cancel();
    }
}
