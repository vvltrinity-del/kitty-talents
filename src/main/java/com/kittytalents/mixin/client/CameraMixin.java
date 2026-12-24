package com.kittytalents.mixin.client;

import com.kittytalents.loader.neoforge.client.event.ViewportEvent;
import com.kittytalents.loader.neoforge.common.NeoForge;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Camera;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** The camera angles event, with the roll vanilla's camera doesn't have. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow @Final private static Vector3f FORWARDS;
    @Shadow @Final private static Vector3f UP;
    @Shadow @Final private static Vector3f LEFT;
    @Shadow @Final private Quaternionf rotation;
    @Shadow @Final private Vector3f forwards;
    @Shadow @Final private Vector3f up;
    @Shadow @Final private Vector3f left;
    @Unique
    private float kt$roll;

    @WrapOperation(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 0))
    private void kt$angles(Camera self, float yaw, float pitch, Operation<Void> original, @Local(argsOnly = true) float partialTick) {
        var event = NeoForge.EVENT_BUS.post(new ViewportEvent.ComputeCameraAngles(self, partialTick, yaw, pitch, 0.0F));
        original.call(self, event.getYaw(), event.getPitch());
        kt$roll = event.getRoll();
        kt$applyRoll(event.getYaw(), event.getPitch(), kt$roll);
    }

    /** Third person from the front looks back, so the roll turns the other way. */
    @WrapOperation(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 1))
    private void kt$mirrored(Camera self, float yaw, float pitch, Operation<Void> original) {
        original.call(self, yaw, pitch);
        kt$applyRoll(yaw, pitch, -kt$roll);
    }

    @Unique
    private void kt$applyRoll(float yaw, float pitch, float roll) {
        if (roll == 0.0F) return;
        float rad = (float) (Math.PI / 180.0D);
        rotation.rotationYXZ((float) Math.PI - yaw * rad, -pitch * rad, -roll * rad);
        FORWARDS.rotate(rotation, forwards);
        UP.rotate(rotation, up);
        LEFT.rotate(rotation, left);
    }
}
