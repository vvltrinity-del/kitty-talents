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
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        // A menu's picture of this player: always at a full tick and in full light, which the world's body never is.
        if (event.getEntity() == mc.player && mc.screen != null && event.getPartialTick() == 1.0F && event.getPackedLight() == 0xF000F0) {
            var cat = ClientTwineState.activeCat(mc);
            if (cat != null) drawCatInstead(mc, event, cat);
            return;
        }
        // Other players get a small marker where the body rests, so they know someone is "in" a cat here.
        if (!flying && TwineMarkers.enabled() && event.getEntity() != mc.player && mc.player != null && event.getEntity().distanceToSqr(mc.player) < 32 * 32) {
            TwineMarkers.label(event.getPoseStack(), event.getMultiBufferSource(),
                    net.minecraft.network.chat.Component.translatable("hud.kittytalents.twine_body", event.getEntity().getGameProfile().getName()),
                    1.0F, event.getPackedLight());
        }
    }

    /** The inventory shows who you are: while Twined, the cat. It takes over the pose the game gave the player. */
    private static void drawCatInstead(net.minecraft.client.Minecraft mc, RenderPlayerEvent.Pre event, com.kittytalents.entity.TalentedCat cat) {
        var player = mc.player;
        float[] own = {cat.yBodyRot, cat.yBodyRotO, cat.getYRot(), cat.yRotO, cat.getXRot(), cat.xRotO, cat.yHeadRot, cat.yHeadRotO};
        turn(cat, player.yBodyRot, player.yBodyRot, player.getYRot(), player.getYRot(), player.getXRot(), player.getXRot(), player.yHeadRot, player.yHeadRot);
        var pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0.0F, 0.35F, 0.0F); // a cat is lower than the box is high
        pose.scale(1.1F, 1.1F, 1.1F);
        com.kittytalents.client.gui.CatPortrait.drawing = true;
        mc.getEntityRenderDispatcher().getRenderer(cat).render(cat, 0.0F, 1.0F, pose, event.getMultiBufferSource(), event.getPackedLight());
        com.kittytalents.client.gui.CatPortrait.drawing = false;
        pose.popPose();
        turn(cat, own[0], own[1], own[2], own[3], own[4], own[5], own[6], own[7]);
    }

    private static void turn(com.kittytalents.entity.TalentedCat cat, float body, float bodyO, float y, float yO, float x, float xO, float head, float headO) {
        cat.yBodyRot = body;
        cat.yBodyRotO = bodyO;
        cat.setYRot(y);
        cat.yRotO = yO;
        cat.setXRot(x);
        cat.xRotO = xO;
        cat.yHeadRot = head;
        cat.yHeadRotO = headO;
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
