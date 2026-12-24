package com.kittytalents.mixin.client;

import com.kittytalents.loader.client.event.ViewportEvent;
import com.kittytalents.loader.common.MinecraftForge;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow
    private boolean panoramicMode;

    @Shadow
    @Final
    private Camera mainCamera;

    @ModifyReturnValue(method = "getFov", at = @At("RETURN"))
    private double kt$fov(double fov, Camera camera, float partialTick, boolean useFovSetting) {
        return panoramicMode ? fov : MinecraftForge.EVENT_BUS.fire(new ViewportEvent.ComputeFov(camera, partialTick, fov)).getFOV();
    }

    /** The camera angles event, with the roll vanilla's camera doesn't have. */
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/Camera;setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V"))
    private void kt$angles(float partialTick, long deadline, PoseStack pose, CallbackInfo ci) {
        var event = MinecraftForge.EVENT_BUS.fire(new ViewportEvent.ComputeCameraAngles(mainCamera, partialTick, mainCamera.getYRot(), mainCamera.getXRot(), 0.0F));
        mainCamera.yRot = event.getYaw();
        mainCamera.xRot = event.getPitch();
        if (event.getRoll() != 0.0F) pose.mulPose(Axis.ZP.rotationDegrees(event.getRoll()));
    }
}
