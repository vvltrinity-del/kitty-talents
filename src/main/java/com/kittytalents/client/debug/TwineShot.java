package com.kittytalents.client.debug;

import com.kittytalents.KittyTalents;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.entity.TwineManager;
import com.kittytalents.registry.ModEntities;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import com.kittytalents.loader.api.distmarker.Dist;
import com.kittytalents.loader.bus.api.SubscribeEvent;

import java.io.File;

/**
 * Playtest 6.1.3: gliding into a cave while Twined, only sky was drawn. At render distance 2 this flies a Twined cat
 * through a 240-block tunnel and logs how many chunk sections are drawn and how far the body is behind.
 * Inactive unless the JVM has {@code -Dkittytalents.twineShot=<output dir>} (Gradle task {@code runTwineShot}).
 */
@com.kittytalents.loader.fml.common.EventBusSubscriber(modid = KittyTalents.MODID, value = Dist.CLIENT)
public final class TwineShot {
    private static final String OUTPUT = System.getProperty("kittytalents.twineShot");
    private static final int LENGTH = 240, GLIDE = 200;
    private static final double SPEED = 1.5D;
    private static int ticks, catId = -1, samples, empty, fewest = Integer.MAX_VALUE;
    private static double farthest, startX, startY, startZ;
    private static float firstPitch, firstYaw, swing;

    private TwineShot() {}

    @SubscribeEvent
    public static void onClientTick(com.kittytalents.loader.neoforge.client.event.ClientTickEvent.Post event) {
        if (OUTPUT == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
        ticks++;
        if (ticks == 20) {
            mc.options.renderDistance().set(2);
            server(mc, (level, player) -> {
                BlockPos from = player.blockPosition();
                for (BlockPos at : BlockPos.betweenClosed(from.offset(-6, -1, -7), from.offset(LENGTH, 12, 7))) {
                    boolean inside = Math.abs(at.getZ() - from.getZ()) <= 2 && at.getY() >= from.getY() && at.getY() <= from.getY() + 4;
                    level.setBlock(at, (inside ? Blocks.AIR : Blocks.STONE).defaultBlockState(), 2);
                }
                TalentedCat cat = ModEntities.TALENTED_CAT.get().create(level);
                startX = player.getX(); startY = player.getY() + 1.5D; startZ = player.getZ();
                cat.moveTo(startX, startY, startZ, -90, 0);
                cat.tame(player);
                cat.setNoGravity(true);
                level.addFreshEntity(cat);
                player.setYRot(50.0F); // where the player looked before Twining must not reach the view
                player.setXRot(35.0F);
                TwineManager.start(player, cat);
                catId = cat.getId();
            });
        }
        if (ticks >= GLIDE && ticks < GLIDE + (LENGTH - 20) / SPEED) {
            double x = startX + (ticks - GLIDE) * SPEED;
            server(mc, (level, player) -> level.getEntity(catId).teleportTo(x, startY, startZ));
            int drawn = mc.levelRenderer.countRenderedSections();
            double behind = mc.gameRenderer.getMainCamera().getPosition().distanceTo(mc.player.position());
            samples++;
            var camera = mc.gameRenderer.getMainCamera();
            if (samples == 1) { firstPitch = camera.getXRot(); firstYaw = camera.getYRot(); }
            swing = Math.max(swing, Math.max(Math.abs(camera.getXRot() - firstPitch), Math.abs(net.minecraft.util.Mth.wrapDegrees(camera.getYRot() - firstYaw))));
            if (drawn == 0) empty++;
            fewest = Math.min(fewest, drawn);
            farthest = Math.max(farthest, behind);
            if (ticks % 10 == 0) KittyTalents.LOGGER.info("[TwineShot] x+{}: {} sections, body {} behind, view pitch {} yaw {}", Math.round(x - startX), drawn, Math.round(behind), Math.round(camera.getXRot()), Math.round(camera.getYRot()));
            if (ticks % 40 == 0) shot(mc, "glide_" + ticks);
        }
        if (ticks == GLIDE + LENGTH) {
            KittyTalents.LOGGER.info("[TwineShot] {} samples, {} with nothing drawn, fewest sections {}, body at most {} blocks behind, view swung {} degrees by itself", samples, empty, fewest, Math.round(farthest), Math.round(swing));
            shot(mc, "after");
            mc.options.renderDistance().set(12);
            mc.stop();
        }
    }

    private interface Step { void run(ServerLevel level, ServerPlayer player); }

    private static void server(Minecraft mc, Step step) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            step.run(player.serverLevel(), player);
        });
    }

    private static void shot(Minecraft mc, String name) {
        new File(OUTPUT).mkdirs();
        try (NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(new File(OUTPUT, name + ".png"));
        } catch (Exception e) {
            KittyTalents.LOGGER.error("[TwineShot] failed", e);
        }
    }
}
