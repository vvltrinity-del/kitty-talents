package com.kittytalents.mixin.client;

import com.kittytalents.loader.client.event.RenderBlockScreenEffectEvent;
import com.kittytalents.loader.common.MinecraftForge;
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
        if (MinecraftForge.EVENT_BUS.post(new RenderBlockScreenEffectEvent())) ci.cancel();
    }
}
