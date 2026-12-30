package com.kittytalents.client.debug;

import com.kittytalents.KittyTalents;
import com.kittytalents.client.twine.ClientTwineState;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.entity.TwineManager;
import com.kittytalents.registry.ModEntities;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import com.kittytalents.loader.api.distmarker.Dist;
import com.kittytalents.loader.eventbus.api.SubscribeEvent;

import java.io.File;

/**
 * Water seen by the player and then by a Twined cat from the same places in a pool (6.1.4 playtest: the cat did not see it).
 * Inactive unless the JVM has {@code -Dkittytalents.waterShot=<output dir>} (Gradle task {@code runWaterShot}).
 */
@com.kittytalents.loader.fml.common.Mod.EventBusSubscriber(modid = KittyTalents.MODID, value = Dist.CLIENT)
public final class WaterShot {
    private static final String OUTPUT = System.getProperty("kittytalents.waterShot");
    private static int ticks;
    private static BlockPos pool;
    private static volatile TalentedCat cat;

    private WaterShot() {}

    /** After TwineInput, which takes the mouse's turn back to zero every tick. */
    @SubscribeEvent(priority = com.kittytalents.loader.eventbus.api.EventPriority.LOWEST)
    public static void onClientTick(com.kittytalents.loader.event.TickEvent.ClientTickEvent event) {
        if (OUTPUT == null || event.phase != com.kittytalents.loader.event.TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
        step(mc, ++ticks);
    }

    private static void step(Minecraft mc, int t) {
        switch (t) {
            case 2 -> server(mc, (level, player) -> player.connection.teleport(0.5D, 100.0D, -600.5D, 0.0F, 0.0F));
            case 40 -> {
                mc.options.pauseOnLostFocus = false;
                pool = new BlockPos(mc.player.getBlockX() & ~15, mc.player.getBlockY() + 1, mc.player.getBlockZ() & ~15);
                server(mc, (level, player) -> {
                    player.setGameMode(GameType.CREATIVE);
                    for (BlockPos p : BlockPos.betweenClosed(pool.offset(-18, -1, -18), pool.offset(34, 14, 34))) {
                        boolean wall = p.getY() < pool.getY() || p.getX() < pool.getX() - 16 || p.getX() > pool.getX() + 32 || p.getZ() < pool.getZ() - 16 || p.getZ() > pool.getZ() + 32;
                        boolean stripe = (p.getX() + p.getZ() & 3) == 0;
                        level.setBlock(p, (p.getY() > pool.getY() + 6 ? Blocks.AIR : wall ? stripe ? Blocks.SEA_LANTERN : Blocks.WHITE_CONCRETE : Blocks.WATER).defaultBlockState(), 2);
                    }
                    player.getAbilities().flying = true;
                    player.onUpdateAbilities();
                });
            }
            // The player: under water, then with the eyes just above it.
            case 80 -> place(mc, 3.0D, 0.0F);
            case 100 -> { shot(mc, "player_under"); place(mc, 3.0D, -40.0F); }
            case 110 -> { shot(mc, "player_under_up"); place(mc, 6.4D, 30.0F); }
            case 120 -> {
                shot(mc, "player_above");
                server(mc, (level, player) -> {
                    TalentedCat c = ModEntities.TALENTED_CAT.get().create(level);
                    c.moveTo(pool.getX() + 8.5D, pool.getY() + 3.0D, pool.getZ() + 8.5D, 0, 0);
                    c.tame(player);
                    c.setCatMode(CatMode.DOCILE);
                    c.setInvulnerable(true);
                    level.addFreshEntity(c);
                    cat = c;
                });
            }
            case 130 -> server(mc, (level, player) -> TwineManager.start(player, cat));
            case 170 -> look(mc, -20.0F);
            case 175 -> { shot(mc, "cat_1"); look(mc, 30.0F); }
            case 185 -> { shot(mc, "cat_2"); look(mc, 20.0F); mc.options.keyUp.setDown(true); mc.options.keyShift.setDown(true); }
            case 215 -> { shot(mc, "cat_3"); look(mc, -75.0F); }
            case 245 -> shot(mc, "cat_4");
            case 250 -> { mc.options.keyUp.setDown(false); mc.options.keyShift.setDown(false); server(mc, (level, player) -> player.setGameMode(GameType.SURVIVAL)); }
            case 260 -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            case 266 -> { // the cat in the player's place
                shot(mc, "cat_inventory");
                mc.setScreen(null);
                server(mc, (level, player) -> {
                    TwineManager.endForPlayer(player, null);
                    for (BlockPos p : BlockPos.betweenClosed(pool.offset(0, 15, -10), pool.offset(16, 15, 40))) level.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
                    player.connection.teleport(pool.getX() + 8.5D, pool.getY() + 16.0D, pool.getZ() + 0.5D, 0.0F, 0.0F);
                    for (var kind : com.kittytalents.core.HandsFree.Kind.values()) if (kind.item() != null) player.getInventory().add(new net.minecraft.world.item.ItemStack(kind.item()));
                    cat.carry(player);
                });
            }
            case 290 -> { mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT); mc.options.keyUp.setDown(true); }
            case 300 -> {
                shot(mc, "carried"); // while walking
                mc.options.keyUp.setDown(false);
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                com.kittytalents.client.gui.PawPanel.pad = true;
                com.kittytalents.client.gui.PawPanel.toggle();
            }
            case 306 -> { shot(mc, "panel_tools"); mc.stop(); }
            default -> { }
        }
    }

    /** Turned by a mouse delta, which is what Twine reads. */
    private static void look(Minecraft mc, float pitch) {
        mc.player.setXRot(pitch);
    }

    private static void place(Minecraft mc, double eyes, float pitch) {
        server(mc, (level, player) -> player.connection.teleport(pool.getX() + 8.5D, pool.getY() + eyes - player.getEyeHeight(), pool.getZ() + 8.5D, 0.0F, pitch));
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
        TalentedCat c = ClientTwineState.activeCat(mc);
        var camera = mc.gameRenderer.getMainCamera();
        KittyTalents.LOGGER.info("[Water] {}: camera {} in {}, cat {}", name, camera.getPosition(), camera.getFluidInCamera(), c == null ? "-" : c.position() + " wet " + c.isInWater());
        new File(OUTPUT).mkdirs();
        try (NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(new File(OUTPUT, name + ".png"));
        } catch (Exception e) {
            KittyTalents.LOGGER.error("[Water] failed", e);
        }
    }
}
