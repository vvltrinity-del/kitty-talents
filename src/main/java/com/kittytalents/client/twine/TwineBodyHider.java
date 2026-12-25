package com.kittytalents.client.twine;

import com.kittytalents.network.PacketSyncTwineBodies;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

/** A Twined player's dormant body is not drawn at all: no model, armor, held items, cape or name tag. */
@net.neoforged.fml.common.EventBusSubscriber(modid = "kittytalents", value = Dist.CLIENT)
public final class TwineBodyHider {
    private TwineBodyHider() {}

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        boolean flying = TwineMorph.hides(event.getEntity().getUUID());
        if (!flying && !PacketSyncTwineBodies.CLIENT_HIDDEN.contains(event.getEntity().getUUID())) return;
        event.setCanceled(true);
        // Other players get a small marker where the body rests, so they know someone is "in" a cat here.
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (!flying && TwineMarkers.enabled() && event.getEntity() != mc.player && mc.player != null && event.getEntity().distanceToSqr(mc.player) < 32 * 32) {
            TwineMarkers.label(event.getPoseStack(), event.getMultiBufferSource(),
                    net.minecraft.network.chat.Component.translatable("hud.kittytalents.twine_body", event.getEntity().getGameProfile().getName()),
                    1.0F, event.getPackedLight());
        }
    }

    /** A flying copy of a player ({@link TwineGhost}) shrinks and grows. */
    @SubscribeEvent
    public static void onRenderGhost(RenderLivingEvent.Pre<?, ?> event) {
        if (!(event.getEntity() instanceof TwineGhost ghost)) return;
        if (TwineMorph.cameraInside(ghost, event.getPartialTick())) {
            event.setCanceled(true);
            return;
        }
        float[] size = ghost.size(event.getPartialTick());
        event.getPoseStack().pushPose();
        event.getPoseStack().scale(size[0], size[1], size[0]);
    }

    @SubscribeEvent
    public static void afterRenderGhost(RenderLivingEvent.Post<?, ?> event) {
        if (event.getEntity() instanceof TwineGhost) event.getPoseStack().popPose();
    }

    @SubscribeEvent
    public static void onRenderHand(net.neoforged.neoforge.client.event.RenderHandEvent event) {
        if (TwineMorph.hidesHand()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        PacketSyncTwineBodies.CLIENT_HIDDEN.clear();
        PacketSyncTwineBodies.CLIENT_CAT_TO_PLAYER.clear();
    }
}
