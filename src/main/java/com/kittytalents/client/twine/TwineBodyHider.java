package com.kittytalents.client.twine;

import com.kittytalents.network.PacketSyncTwineBodies;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;

/** A Twined player's dormant body is not drawn at all: no model, armor, held items, cape or name tag. */
public final class TwineBodyHider {
    private TwineBodyHider() {}
    /** Called before a player model is drawn (LivingEntityRendererMixin); true skips drawing it. */
    public static boolean onRenderPlayer(AvatarRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(state.id) instanceof net.minecraft.world.entity.player.Player player)) return false;
        if (player instanceof TwineGhost ghost) return TwineMorph.cameraInside(ghost, state.ageInTicks - ghost.tickCount);
        boolean flying = TwineMorph.hides(player.getUUID());
        if (!flying && !PacketSyncTwineBodies.CLIENT_HIDDEN.contains(player.getUUID())) return false;
        // Other players get a small marker where the body rests, so they know someone is "in" a cat here.
        if (!flying && TwineMarkers.enabled() && player != mc.player && mc.player != null && player.distanceToSqr(mc.player) < 32 * 32) {
            TwineMarkers.label(poseStack, collector,
                    net.minecraft.network.chat.Component.translatable("hud.kittytalents.twine_body", player.getGameProfile().name()),
                    1.0F, state.lightCoords, camera);
        }
        return true;
    }
    /** How big a flying copy of a player is drawn (x/z and y), or null for anything else. */
    public static float[] ghostSize(AvatarRenderState state) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        return mc.level != null && mc.level.getEntity(state.id) instanceof TwineGhost ghost ? ghost.size(state.ageInTicks - ghost.tickCount) : null;
    }

    public static void onLogout() {
        PacketSyncTwineBodies.CLIENT_HIDDEN.clear();
        PacketSyncTwineBodies.CLIENT_CAT_TO_PLAYER.clear();
    }
}
