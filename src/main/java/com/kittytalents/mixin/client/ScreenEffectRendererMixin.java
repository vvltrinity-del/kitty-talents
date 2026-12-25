package com.kittytalents.mixin.client;

import com.kittytalents.loader.neoforge.client.event.RenderBlockScreenEffectEvent;
import com.kittytalents.loader.neoforge.common.NeoForge;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {
    @Inject(method = "renderScreenEffect", at = @At("HEAD"), cancellable = true)
    private static void kt$overlay(Minecraft minecraft, PoseStack poseStack, CallbackInfo ci) {
        if (NeoForge.EVENT_BUS.post(new RenderBlockScreenEffectEvent()).isCanceled()) ci.cancel();
    }
}
