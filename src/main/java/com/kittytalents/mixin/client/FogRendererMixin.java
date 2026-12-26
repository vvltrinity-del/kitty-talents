package com.kittytalents.mixin.client;

import com.kittytalents.client.twine.TwineWater;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Water fog for the Twined view, which the game keeps for the player's own camera. */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void kt$twineWater(Camera camera, FogRenderer.FogMode mode, float distance, boolean thick, float partialTick, CallbackInfo ci) {
        if (camera.getFluidInCamera() == FogType.WATER) RenderSystem.setShaderFogEnd(TwineWater.fogEnd(RenderSystem.getShaderFogEnd()));
    }
}
