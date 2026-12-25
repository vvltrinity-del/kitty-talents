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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.io.File;

/**
 * Films the Twine animation: a player Twines with a cat four blocks away and untwines again, one picture per tick.
 * Inactive unless the JVM has {@code -Dkittytalents.morphShot=<output dir>} (Gradle task {@code runMorphShot}).
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = KittyTalents.MODID, value = Dist.CLIENT)
public final class MorphShot {
    private static final String OUTPUT = System.getProperty("kittytalents.morphShot");
    private static final int IN = 120, OUT = 190, LENGTH = 26;
    private static final java.util.Map<String, NativeImage> FILM = new java.util.LinkedHashMap<>();
    private static int ticks, catId = -1;

    private MorphShot() {}

    @SubscribeEvent
    public static void onClientTick(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
        if (OUTPUT == null || event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
        ticks++;
        if (ticks == 20) server(mc, (level, player) -> {
            BlockPos from = player.blockPosition().above(20);
            for (BlockPos at : BlockPos.betweenClosed(from.offset(-12, -1, -12), from.offset(12, 8, 12)))
                level.setBlock(at, (at.getY() < from.getY() ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState(), 2);
            player.teleportTo(level, from.getX() + 0.5D, from.getY(), from.getZ() - 3.5D, 0.0F, 18.0F);
            player.getInventory().setItem(player.getInventory().selected, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_HELMET));
            level.setDayTime(6000);
            TalentedCat cat = ModEntities.TALENTED_CAT.get().create(level);
            cat.moveTo(from.getX() + 0.5D, from.getY(), from.getZ() + 0.5D, 180, 0);
            cat.tame(player);
            cat.setCatMode(com.kittytalents.entity.CatMode.STAY);
            level.addFreshEntity(cat);
            catId = cat.getId();
        });
        if (ticks == IN) server(mc, (level, player) -> TwineManager.start(player, (TalentedCat) level.getEntity(catId)));
        if (ticks == OUT) server(mc, (level, player) -> com.kittytalents.network.PacketTwineAction.apply(player, catId,
                com.kittytalents.network.PacketTwineAction.ActionType.TWINE_STOP, 0.0F));
        if (ticks >= IN && ticks < IN + LENGTH) FILM.put("in_" + (ticks - IN), Screenshot.takeScreenshot(mc.getMainRenderTarget()));
        if (ticks >= OUT && ticks < OUT + LENGTH) FILM.put("out_" + (ticks - OUT), Screenshot.takeScreenshot(mc.getMainRenderTarget()));
        if (ticks == OUT + LENGTH + 10) {
            KittyTalents.LOGGER.info("[MorphShot] camera on the player again: {}, player {} from the cat", mc.getCameraEntity() == mc.player,
                    mc.player.distanceTo(mc.level.getEntity(catId)));
            new File(OUTPUT).mkdirs();
            FILM.forEach((name, image) -> {
                try (image) {
                    image.writeToFile(new File(OUTPUT, name + ".png"));
                } catch (Exception e) {
                    KittyTalents.LOGGER.error("[MorphShot] failed", e);
                }
            });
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
}
