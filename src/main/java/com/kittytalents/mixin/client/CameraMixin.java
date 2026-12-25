package com.kittytalents.mixin.client;

import com.kittytalents.client.twine.TwineCamera;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void kt$onAlignWithEntity(float partialTick, CallbackInfo ci) {
        float[] angles = TwineCamera.computeCameraAngles();
        if (angles != null) {
            this.setRotation(angles[0], angles[1]);
        }
    }
}
