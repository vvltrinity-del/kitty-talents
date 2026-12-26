package com.kittytalents.client.twine;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;

/**
 * Water around a Twined cat. The game draws its thick water fog only when the camera is the player; for any other camera
 * it starts at 96 blocks, so the water a cat swam in looked like clear air (6.1.4 playtest).
 */
public final class TwineWater {
    private static final int CLEAR = 600;
    /** Ticks the view has been under water, as LocalPlayer counts them. */
    private static int ticks;

    private TwineWater() {}

    static void tick(Minecraft mc) {
        ticks = Mth.clamp(ticks + (under(mc) ? 1 : -10), 0, CLEAR);
    }

    private static boolean under(Minecraft mc) {
        return (ClientTwineState.isTwined() || TwineMorph.cameraActive()) && !(mc.getCameraEntity() instanceof LocalPlayer)
                && mc.gameRenderer.getMainCamera().getFluidInCamera() == FogType.WATER;
    }

    /** Where the water fog ends for this camera; {@code end} is the game's own distance. */
    public static float fogEnd(float end) {
        return under(Minecraft.getInstance()) ? Math.min(end, 96.0F * Math.max(0.25F, vision(ticks))) : end;
    }

    /** The eyes get used to the water, just like the player's (LocalPlayer#getWaterVision). */
    static float vision(int ticks) {
        return 0.6F * Mth.clamp(ticks / 100.0F, 0.0F, 1.0F) + 0.4F * Mth.clamp((ticks - 100) / 500.0F, 0.0F, 1.0F);
    }
}
