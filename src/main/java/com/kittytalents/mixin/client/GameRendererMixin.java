package com.kittytalents.mixin.client;

import com.kittytalents.loader.neoforge.client.event.ViewportEvent;
import com.kittytalents.loader.neoforge.common.NeoForge;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow
    private boolean panoramicMode;

    @ModifyReturnValue(method = "getFov", at = @At("RETURN"))
    private double kt$fov(double fov, Camera camera, float partialTick, boolean useFovSetting) {
        return panoramicMode ? fov : NeoForge.EVENT_BUS.post(new ViewportEvent.ComputeFov(camera, partialTick, fov)).getFOV();
    }
}
