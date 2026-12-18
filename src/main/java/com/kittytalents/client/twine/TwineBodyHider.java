package com.kittytalents.client.twine;

import com.kittytalents.network.PacketSyncTwineBodies;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderAvatarEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** A Twined player's dormant body is not drawn at all: no model, armor, held items, cape or name tag. */
@Mod.EventBusSubscriber(modid = "kittytalents", value = Dist.CLIENT)
public final class TwineBodyHider {
    private TwineBodyHider() {}

    @SubscribeEvent
    public static boolean onRenderPlayer(RenderAvatarEvent.Pre event) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(event.getState().id) instanceof net.minecraft.world.entity.player.Player player)) return false;
        if (!PacketSyncTwineBodies.CLIENT_HIDDEN.contains(player.getUUID())) return false;
        // Other players get a small marker where the body rests, so they know someone is "in" a cat here.
        if (TwineMarkers.enabled() && player != mc.player && mc.player != null && player.distanceToSqr(mc.player) < 32 * 32) {
            TwineMarkers.label(event.getPoseStack(), event.getNodeCollector(),
                    net.minecraft.network.chat.Component.translatable("hud.kittytalents.twine_body", player.getGameProfile().name()),
                    1.0F, event.getState().lightCoords, event.getCameraState());
        }
        return true;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        PacketSyncTwineBodies.CLIENT_HIDDEN.clear();
        PacketSyncTwineBodies.CLIENT_CAT_TO_PLAYER.clear();
    }
}
