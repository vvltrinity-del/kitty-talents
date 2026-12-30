package com.kittytalents.client.debug;

import com.kittytalents.KittyTalents;
import com.kittytalents.client.gui.PawPanel;
import com.kittytalents.client.twine.ClientTwineState;
import com.kittytalents.core.CatDirectory;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.entity.TwineManager;
import com.kittytalents.network.PacketConductCat;
import com.kittytalents.registry.ModEntities;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;

import java.io.File;
import java.util.UUID;

/**
 * What the 6.1.3 playtest found, in a real client: a cat called from an unloaded chunk at render distance 2, creative
 * flight while Twined, and the paw panel used while walking. Logs PASS or FAIL per check.
 * Inactive unless the JVM has {@code -Dkittytalents.playtestShot=<output dir>} (Gradle task {@code runPlaytestShot}).
 */
@net.neoforged.fml.common.EventBusSubscriber(modid = KittyTalents.MODID, value = Dist.CLIENT)
public final class PlaytestShot {
    private static final String OUTPUT = System.getProperty("kittytalents.playtestShot");
    private static int ticks, failed;
    private static volatile UUID catId;
    private static volatile double serverY;
    private static double y0, x0, z0;
    private static float yaw0;

    private PlaytestShot() {}

    @SubscribeEvent
    public static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        if (OUTPUT == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
        try {
            step(mc, ++ticks);
        } catch (Exception e) {
            KittyTalents.LOGGER.error("[Playtest] FAIL at tick {}", ticks, e);
            mc.stop();
        }
    }

    private static void step(Minecraft mc, int t) throws Exception {
        switch (t) {
            case 2 -> server(mc, (level, player) -> { // a dry place of its own, away from the other scenes
                level.setBlockAndUpdate(new BlockPos(0, 99, 600), Blocks.STONE.defaultBlockState());
                player.connection.teleport(0.5D, 100.0D, 600.5D, 0.0F, 0.0F);
            });
            case 60 -> {
                mc.options.renderDistance().set(2);
                mc.options.pauseOnLostFocus = false;
                server(mc, (level, player) -> {
                    player.setGameMode(GameType.CREATIVE);
                    player.getAbilities().flying = false;
                    player.onUpdateAbilities();
                    BlockPos at = player.blockPosition();
                    for (BlockPos p : BlockPos.betweenClosed(at.offset(-20, -1, -20), at.offset(20, 14, 20)))
                        level.setBlock(p, (p.getY() < at.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
                    TalentedCat cat = ModEntities.TALENTED_CAT.get().create(level);
                    BlockPos far = at.offset(400, 0, 0);
                    level.getChunk(far);
                    cat.moveTo(far.getX() + 0.5D, level.getMaxBuildHeight() - 20, far.getZ() + 0.5D, 0, 0);
                    cat.setNoGravity(true);
                    cat.tame(player);
                    cat.setCatMode(CatMode.DOCILE);
                    cat.setOrderedToSit(true);
                    level.addFreshEntity(cat);
                    CatDirectory.get(level).updateCat(cat);
                    catId = cat.getUUID();
                });
            }
            case 300 -> server(mc, (level, player) -> {
                KittyTalents.LOGGER.info("[Playtest] cat loaded before the call: {}", PacketConductCat.findLoaded(level.getServer(), catId) != null);
                KittyTalents.LOGGER.info("[Playtest] call: {}", PacketConductCat.request(player, catId, PacketConductCat.Action.TO_SELF));
            });
            case 380 -> {
                TalentedCat cat = null;
                for (var e : mc.level.entitiesForRendering()) if (e.getUUID().equals(catId)) cat = (TalentedCat) e;
                check("called cat is beside the player on the client", cat != null && cat.distanceTo(mc.player) < 8,
                        cat == null ? "not there" : Math.round(cat.distanceTo(mc.player)) + " blocks away");
                shot(mc, "called");
                server(mc, (level, player) -> {
                    TalentedCat c = PacketConductCat.findLoaded(level.getServer(), catId);
                    c.setNoGravity(false);
                    c.setOrderedToSit(false);
                    TwineManager.start(player, c);
                });
            }
            // Double jump, then hold it.
            case 440 -> { y0 = cat(mc).getY(); mc.options.keyJump.setDown(true); }
            case 442 -> mc.options.keyJump.setDown(false);
            case 444 -> mc.options.keyJump.setDown(true);
            case 464 -> {
                mc.options.keyJump.setDown(false);
                check("double jump starts creative flight", cat(mc).isTwineFlying() && cat(mc).getY() > y0 + 4, "rose " + (cat(mc).getY() - y0));
            }
            case 480 -> y0 = cat(mc).getY();
            case 500 -> {
                server(mc, (level, player) -> serverY = PacketConductCat.findLoaded(level.getServer(), catId).getY());
                check("hovers", Math.abs(cat(mc).getY() - y0) < 0.1, "moved " + (cat(mc).getY() - y0));
            }
            case 505 -> {
                check("server agrees on the height", Math.abs(serverY - cat(mc).getY()) < 1.0, serverY + " against " + cat(mc).getY());
                PawPanel.toggle();
            }
            case 510 -> { shot(mc, "flying_panel"); mc.options.keyShift.setDown(true); }
            case 560 -> {
                mc.options.keyShift.setDown(false);
                check("landing stops it", !cat(mc).isTwineFlying() && cat(mc).onGround(), "y " + cat(mc).getY());
                tapRow(mc, 8); // four abilities, dodge, synergy, fly, untwine, close: untwine is the eighth
            }
            case 600 -> {
                check("tapped Untwine", !ClientTwineState.isTwined(), "still twined");
                check("panel stays open and is no screen", PawPanel.isOpen() && mc.screen == null, "screen " + mc.screen);
                x0 = mc.player.getX(); z0 = mc.player.getZ();
                mc.options.keyUp.setDown(true);
            }
            case 605 -> tapRow(mc, 3); // Twine: no cat in view, so only a message
            case 610 -> shot(mc, "walking_panel");
            case 620 -> {
                double walked = Math.hypot(mc.player.getX() - x0, mc.player.getZ() - z0);
                check("walks on while a button is tapped", walked > 2.5 && mc.options.keyUp.isDown() && !mc.mouseHandler.isMouseGrabbed(), "walked " + walked);
                mc.options.keyUp.setDown(false);
                yaw0 = mc.player.getYRot();
                move(mc, 0.3, 0.5);
                button(mc, 0, 1);
            }
            case 622 -> move(mc, 0.4, 0.5);
            case 624 -> {
                button(mc, 0, 0);
                check("dragging beside the panel looks around", Math.abs(mc.player.getYRot() - yaw0) > 2, "turned " + (mc.player.getYRot() - yaw0));
                server(mc, (level, player) -> player.setGameMode(GameType.SURVIVAL));
                mc.player.setXRot(80);
            }
            case 640 -> { move(mc, 0.3, 0.5); mc.player.setXRot(80); button(mc, 0, 1); }
            case 655 -> check("holding beside the panel mines", mc.gameMode.isDestroying(), "not mining, looking at " + mc.hitResult.getType());
            case 656 -> button(mc, 0, 0);
            case 660 -> { check("letting go stops mining", !mc.gameMode.isDestroying() && !mc.options.keyAttack.isDown(), "still mining"); tapRow(mc, PawPanel.rows()); }
            case 670 -> {
                check("tapped Close", !PawPanel.isOpen(), "still open");
                mc.setWindowActive(true);
                mc.mouseHandler.grabMouse();
                PawPanel.pad = true; // as on a phone
                PawPanel.toggle();
                mc.player.setXRot(0);
                server(mc, (level, player) -> player.setGameMode(GameType.CREATIVE));
            }
            case 675 -> { shot(mc, "phone_panel"); x0 = mc.player.getX(); z0 = mc.player.getZ(); tapPad(mc, "FORWARD"); }
            case 685 -> tapRow(mc, 3); // Twine: no cat in view, only a message
            case 695 -> {
                check("phone: the mouse is free, so taps have a place", !mc.mouseHandler.isMouseGrabbed(), "captured");
                check("phone: walks on while a button is tapped", Math.hypot(mc.player.getX() - x0, mc.player.getZ() - z0) > 2.5 && PawPanel.isOpen(), "stood still");
                tapPad(mc, "FORWARD");
            }
            case 700 -> {
                check("phone: the same arrow stops it", !mc.options.keyUp.isDown(), "still walking");
                double[] at = PawPanel.padCentre("STOP");
                move(mc, at[0] / mc.getWindow().getGuiScaledWidth(), at[1] / mc.getWindow().getGuiScaledHeight());
                button(mc, 0, 1);
            }
            case 702 -> {
                double[] at = PawPanel.padCentre("BACK");
                move(mc, at[0] / mc.getWindow().getGuiScaledWidth(), at[1] / mc.getWindow().getGuiScaledHeight());
            }
            case 710 -> { check("phone: dragging steers", mc.options.keyDown.isDown() && !mc.options.keyUp.isDown(), "not walking back"); button(mc, 0, 0); }
            case 712 -> { check("phone: lifting the finger stops", !mc.options.keyDown.isDown(), "still walking"); tapPad(mc, "JUMP"); }
            case 713, 714 -> jumped |= mc.options.keyJump.isDown() || !mc.player.onGround();
            case 720 -> {
                check("phone: jumps", jumped, "stayed on the ground");
                server(mc, (level, player) -> com.kittytalents.network.PacketTwineAction.apply(player, PacketConductCat.findLoaded(level.getServer(), catId).getId(), com.kittytalents.network.PacketTwineAction.ActionType.TWINE_START, 0.0F));
            }
            case 780 -> {
                check("phone: Twined with the panel open", ClientTwineState.isTwined() && PawPanel.isOpen(), "not twined");
                if (!ClientTwineState.isTwined()) return;
                shot(mc, "phone_twined");
                x0 = cat(mc).getX(); z0 = cat(mc).getZ();
                slot0 = mc.player.getInventory().selected;
                tapPad(mc, "FORWARD");
            }
            case 785 -> {
                tapRow(mc, 5); // dodge
                net.minecraft.client.KeyMapping.click(mc.options.keyHotbarSlots[(slot0 + 3) % 9].getKey());
                mc.player.getInventory().swapPaint(1.0D); // the mouse wheel
            }
            case 800 -> {
                check("phone: the cat walks on while a button is tapped", Math.hypot(cat(mc).getX() - x0, cat(mc).getZ() - z0) > 2.5, "stood still");
                check("the sleeping body keeps its hotbar slot", mc.player.getInventory().selected == slot0, "slot " + mc.player.getInventory().selected);
                tapPad(mc, "STOP");
                tapRow(mc, PawPanel.rows());
            }
            case 810 -> {
                check("phone: Close closes it", !PawPanel.isOpen() && !mc.options.keyUp.isDown(), "still open");
                KittyTalents.LOGGER.info("[Playtest] done, {} failed", failed);
                mc.options.renderDistance().set(12);
                mc.stop();
            }
            default -> { }
        }
    }

    private static TalentedCat cat(Minecraft mc) { return ClientTwineState.activeCat(mc); }

    private static void check(String what, boolean ok, String detail) {
        if (!ok) failed++;
        KittyTalents.LOGGER.info("[Playtest] {} {}{}", ok ? "PASS" : "FAIL", what, ok ? "" : ": " + detail);
    }

    private static boolean jumped;
    private static int slot0;

    private static void tapPad(Minecraft mc, String cell) throws Exception {
        double[] at = PawPanel.padCentre(cell);
        move(mc, at[0] / mc.getWindow().getGuiScaledWidth(), at[1] / mc.getWindow().getGuiScaledHeight());
        button(mc, 0, 1);
        button(mc, 0, 0);
    }

    /** Taps the n-th button of the panel (from 1) through vanilla's own mouse handling. */
    private static void tapRow(Minecraft mc, int n) throws Exception {
        double[] at = PawPanel.rowCentre(n);
        move(mc, at[0] / mc.getWindow().getGuiScaledWidth(), at[1] / mc.getWindow().getGuiScaledHeight());
        button(mc, 0, 1);
        button(mc, 0, 0);
    }

    private static void move(Minecraft mc, double x, double y) throws Exception {
        var m = MouseHandler.class.getDeclaredMethod("onMove", long.class, double.class, double.class);
        m.setAccessible(true);
        m.invoke(mc.mouseHandler, mc.getWindow().getWindow(), x * mc.getWindow().getScreenWidth(), y * mc.getWindow().getScreenHeight());
    }

    private static void button(Minecraft mc, int button, int action) throws Exception {
        var m = MouseHandler.class.getDeclaredMethod("onPress", long.class, int.class, int.class, int.class);
        m.setAccessible(true);
        m.invoke(mc.mouseHandler, mc.getWindow().getWindow(), button, action, 0);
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
            KittyTalents.LOGGER.error("[Playtest] failed", e);
        }
    }
}
