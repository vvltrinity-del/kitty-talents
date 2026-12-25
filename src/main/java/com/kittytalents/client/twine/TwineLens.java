package com.kittytalents.client.twine;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** What the camera looks through while it glides between the player's eyes and the cat's. Never added to the world. */
final class TwineLens extends Marker {
    private float eyes;

    TwineLens(Level level) {
        super(net.minecraft.world.entity.EntityTypes.MARKER, level);
    }

    void moveEyes(Vec3 to, float eyeHeight) {
        setOldPosAndRot();
        eyes = eyeHeight;
        refreshDimensions(); // reads the eye height below
        setPos(to.x, to.y - eyeHeight, to.z);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.fixed(0.0F, 0.0F).withEyeHeight(eyes);
    }

    /** It looks where the player looks. While Twined, TwineCamera decides that. */
    @Override
    public float getViewYRot(float partialTick) {
        var player = Minecraft.getInstance().player;
        return player == null ? 0.0F : player.getViewYRot(partialTick);
    }

    @Override
    public float getViewXRot(float partialTick) {
        var player = Minecraft.getInstance().player;
        return player == null ? 0.0F : player.getViewXRot(partialTick);
    }
}
