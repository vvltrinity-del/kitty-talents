package com.kittytalents.client;

import com.kittytalents.KittyTalents;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.entity.TwineManager;
import com.kittytalents.network.PacketTwineAction;
import com.kittytalents.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * Films the Twine animation: a player Twines with a cat four blocks away and untwines again, one picture per tick in
 * {@code run/screenshots/morph_*.png}, then quits. Off unless {@code ./gradlew runClient -PtestWorld=<save> -PmorphShot}.
 */
public final class MorphShot {
    private static final boolean ENABLED = Boolean.getBoolean("kittytalents.morphShot");
    private static final int IN = 140, OUT = 210, LENGTH = 26;
    private static int ticks, catId = -1;

    private MorphShot() {}

    public static void onClientTick() {
        if (!ENABLED) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
        ticks++;
        if (ticks == 20) server(mc, (level, player) -> {
            BlockPos from = player.blockPosition().above(20);
            for (BlockPos at : BlockPos.betweenClosed(from.offset(-12, -1, -12), from.offset(12, 8, 12)))
                level.setBlock(at, (at.getY() < from.getY() ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState(), 2);
            player.teleportTo(level, from.getX() + 0.5D, from.getY(), from.getZ() - 3.5D, java.util.Set.of(), 0.0F, 18.0F, true);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
            TalentedCat cat = ModEntities.TALENTED_CAT.get().create(level, EntitySpawnReason.COMMAND);
            cat.snapTo(from.getX() + 0.5D, from.getY(), from.getZ() + 0.5D, 180, 0);
            cat.tame(player);
            cat.setCatMode(com.kittytalents.entity.CatMode.STAY);
            level.addFreshEntity(cat);
            catId = cat.getId();
        });
        if (ticks == IN) server(mc, (level, player) -> TwineManager.start(player, (TalentedCat) level.getEntity(catId)));
        if (ticks == OUT) server(mc, (level, player) -> PacketTwineAction.apply(player, catId, PacketTwineAction.ActionType.TWINE_STOP, 0.0F));
        if (ticks >= IN && ticks < IN + LENGTH) shot(mc, "in_" + (ticks - IN));
        if (ticks >= OUT && ticks < OUT + LENGTH) shot(mc, "out_" + (ticks - OUT));
        if (ticks == OUT + LENGTH + 30) {
            KittyTalents.LOGGER.info("[MorphShot] camera on the player again: {}, player {} from the cat", mc.getCameraEntity() == mc.player,
                    mc.player.distanceTo(mc.level.getEntity(catId)));
            mc.stop();
        }
    }

    private interface Step { void run(ServerLevel level, ServerPlayer player); }

    private static void server(Minecraft mc, Step step) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            step.run((ServerLevel) player.level(), player);
        });
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "morph_" + name + ".png", mc.gameRenderer.mainRenderTarget(), 1, msg -> { });
    }
}
