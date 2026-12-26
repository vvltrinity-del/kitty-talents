package com.kittytalents.mixin.client;

import com.kittytalents.client.twine.TwineWater;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.WaterFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Water fog for the Twined view, which the game keeps for the player's own camera. */
@Mixin(WaterFogEnvironment.class)
public abstract class WaterFogMixin {
    @Inject(method = "setupFog", at = @At("TAIL"))
    private void kt$twineWater(FogData fog, Camera camera, ClientLevel level, float distance, DeltaTracker delta, CallbackInfo ci) {
        float end = TwineWater.fogEnd(fog.environmentalEnd);
        if (end == fog.environmentalEnd) return;
        fog.environmentalEnd = fog.skyEnd = fog.cloudEnd = end;
    }
}
