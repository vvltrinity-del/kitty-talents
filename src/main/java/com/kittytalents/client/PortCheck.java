package com.kittytalents.client;

import com.kittytalents.KittyTalents;
import com.kittytalents.client.gui.CatTalentScreen;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.inventory.CatTalentMenu;
import com.kittytalents.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import com.kittytalents.platform.event.TickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Developer check for the Minecraft 26.3 port, off unless the JVM runs with {@code -Dkittytalents.portCheck=true}
 * ({@code ./gradlew runClient -PtestWorld=<save> -PportCheck}). Once in a world it saves screenshots of the cats
 * nearby (it adds a row of cats in armor), every companion screen tab and the client-only screens to {@code run/screenshots/kt_*.png}, then quits.
 */
public final class PortCheck {
    private PortCheck() {}

    private static final boolean ENABLED = Boolean.getBoolean("kittytalents.portCheck");
    private static final int SETTLE = 200;
    private static final int STEP = 30;
    private static int ticks;
    private static List<Runnable> steps;
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        MorphShot.onClientTick();
        if (!ENABLED) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        ticks++;
        if (ticks == SETTLE - 180) dryLand(mc);
        if (ticks == SETTLE - 120) spawnArmorRow(mc);
        if (ticks == SETTLE - 20) mc.player.setXRot(28.0F); // look down at the cats in front
        if (ticks < SETTLE) return;
        if (steps == null) steps = buildSteps(mc);
        int index = (ticks - SETTLE) / STEP;
        if ((ticks - SETTLE) % STEP != 0) return;
        if (index < steps.size()) {
            try {
                steps.get(index).run();
            } catch (Throwable t) {
                KittyTalents.LOGGER.error("[PortCheck] step {} failed", index, t);
            }
        } else if (index == steps.size() + 2) {
            KittyTalents.LOGGER.info("[PortCheck] done");
            mc.stop();
        }
    }

    /**
     * Cats in front of the player, left to right: iron (hand-made cat texture), copper (none, so one is generated in its
     * colours), diamond and leather. With a resource pack that retextures one of them, that cat should show it.
     */
    private static void spawnArmorRow(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (server == null) return;
        Item[][] sets = {
                {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS},
                {Items.COPPER_HELMET, Items.COPPER_CHESTPLATE, Items.COPPER_LEGGINGS, Items.COPPER_BOOTS},
                {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS},
                {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS}};
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            ServerLevel level = (ServerLevel) player.level();
            Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
            for (int i = 0; i < sets.length; i++) {
                TalentedCat cat = ModEntities.TALENTED_CAT.get().create(level, EntitySpawnReason.COMMAND);
                if (cat == null) return;
                double side = (i - (sets.length - 1) / 2.0D) * 1.1D; // to the player's right
                cat.snapTo(player.getX() + ahead.x * 2.2D - ahead.z * side, player.getY(),
                        player.getZ() + ahead.z * 2.2D + ahead.x * side, player.getYRot() + 130.0F, 0.0F);
                cat.setYBodyRot(cat.getYRot());
                cat.setYHeadRot(cat.getYRot());
                cat.setNoAi(true);
                for (int slot = 1; slot <= 4; slot++) cat.setArmorSlotItem(slot, new ItemStack(sets[i][slot - 1]));
                level.addFreshEntity(cat);
            }
        });
    }

    /** The world keeps what the last run did to it (one ended with the player drowned), so every run gets a fresh stage. */
    private static void dryLand(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (server == null) return;
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            ServerLevel level = (ServerLevel) player.level();
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            player.setHealth(player.getMaxHealth());
            player.setAirSupply(player.getMaxAirSupply());
            var at = new net.minecraft.core.BlockPos(player.getBlockX(), 200, player.getBlockZ());
            for (var p : net.minecraft.core.BlockPos.betweenClosed(at.offset(-12, 0, -12), at.offset(12, 24, 12)))
                level.setBlock(p, p.getY() == 200 ? net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            for (var old : level.getEntitiesOfClass(TalentedCat.class, new net.minecraft.world.phys.AABB(at).inflate(40.0D))) old.discard();
            player.teleportTo(at.getX() + 0.5D, 201.0D, at.getZ() + 0.5D);
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "time set noon");
        });
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1,
                msg -> KittyTalents.LOGGER.info("[PortCheck] saved {}", name));
    }

    /** A left click on a tab, as the game delivers it (the button numbers changed in 26.3 and the tabs stopped working). */
    private static void clickTab(CatTalentScreen screen, int tab) {
        int w = Math.min(58, screen.cw() / 7 - 2);
        double x = screen.cx() + tab * (w + 2) + w / 2.0D, y = screen.cy() - 28 - 7;
        screen.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(x, y,
                new net.minecraft.client.input.MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
        if (screen.currentTab() == tab) KittyTalents.LOGGER.info("[PortCheck] tab {} clicked", tab);
        else KittyTalents.LOGGER.error("[PortCheck] a click on tab {} did nothing", tab);
    }

    private static net.minecraft.core.BlockPos incubatorPos;

    private static void incubator(Minecraft mc, boolean place) {
        var server = mc.getSingleplayerServer();
        if (server == null) return;
        if (place) {
            mc.player.setXRot(0.0F);
            incubatorPos = net.minecraft.core.BlockPos.containing(mc.player.getEyePosition()
                    .add(Vec3.directionFromRotation(0.0F, mc.player.getYRot()).scale(2.0D)));
        }
        server.execute(() -> {
            ServerLevel level = (ServerLevel) server.getPlayerList().getPlayers().get(0).level();
            if (!place) {
                level.removeBlock(incubatorPos, false);
                return;
            }
            level.setBlockAndUpdate(incubatorPos, com.kittytalents.registry.ModBlocks.KITTEN_INCUBATOR.get().defaultBlockState());
            if (level.getBlockEntity(incubatorPos) instanceof com.kittytalents.block.KittenIncubatorBlockEntity be) {
                be.getInventory().setStackInSlot(0, new ItemStack(Items.COD, 5));
                be.getInventory().setStackInSlot(1, new ItemStack(com.kittytalents.registry.ModItems.CATNIP.get(), 5));
            }
        });
    }

    /** Puts the Twined cat at the bottom of a glass tank, four blocks of water deep; nobody presses a key. */
    private static void sinkCat(Minecraft mc, TalentedCat cat) {
        var server = mc.getSingleplayerServer();
        if (server == null) return;
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            ServerLevel level = (ServerLevel) player.level();
            var base = player.blockPosition().above(12);
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = 0; y <= 5; y++) {
                boolean wall = y == 0 || Math.abs(x) == 3 || Math.abs(z) == 3;
                if (!wall && y == 5) continue;
                level.setBlockAndUpdate(base.offset(x, y, z), (wall ? net.minecraft.world.level.block.Blocks.GLASS
                        : net.minecraft.world.level.block.Blocks.WATER).defaultBlockState());
            }
            if (level.getEntity(cat.getId()) instanceof TalentedCat c) c.teleportTo(base.getX() + 0.5D, base.getY() + 1.0D, base.getZ() + 0.5D);
            swimSurface = base.getY() + 5.0D;
        });
    }

    private static volatile double swimSurface;

    private static void logSwim(Minecraft mc) {
        TalentedCat c = mc.level.getEntitiesOfClass(TalentedCat.class, mc.player.getBoundingBox().inflate(32.0D)).stream()
                .filter(TalentedCat::isTwined).findFirst().orElse(null);
        if (c == null) KittyTalents.LOGGER.error("[PortCheck] swim: no Twined cat");
        else KittyTalents.LOGGER.info("[PortCheck] swim: feet {} blocks under the surface, in water {}",
                String.format(java.util.Locale.ROOT, "%.2f", swimSurface - c.getY()), c.isInWater());
    }

    private static List<Runnable> buildSteps(Minecraft mc) {
        List<Runnable> s = new ArrayList<>();
        s.add(() -> shot(mc, "kt_world"));
        // Prefer the player's own cat (the owner sees every control); else the nearest one.
        TalentedCat cat = mc.level.getEntitiesOfClass(TalentedCat.class, mc.player.getBoundingBox().inflate(24.0D)).stream()
                .min(Comparator.<TalentedCat>comparingInt(c -> c.isOwnedBy(mc.player) ? 0 : 1)
                        .thenComparingDouble(c -> c.distanceToSqr(mc.player))).orElse(null);
        KittyTalents.LOGGER.info("[PortCheck] player {} ({}), nearest cat {}", mc.player.getName().getString(),
                mc.player.getUUID(), cat == null ? "none" : cat.getId());
        if (cat != null) {
            s.add(() -> mc.gui.setScreen(new CatTalentScreen(new CatTalentMenu(0, mc.player.getInventory(), cat),
                    mc.player.getInventory(), cat.getName())));
            for (int tab = 0; tab < 7; tab++) {
                final int t = tab;
                s.add(() -> {
                    if (mc.gui.screen() instanceof CatTalentScreen screen) clickTab(screen, t);
                });
                s.add(() -> shot(mc, "kt_tab_" + t));
            }
            // Input path check: the "3" key selects the third tab (Gear).
            s.add(() -> {
                if (mc.gui.screen() instanceof CatTalentScreen screen) {
                    screen.keyPressed(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_3, 0, 0));
                }
            });
            s.add(() -> shot(mc, "kt_key_gear"));
        }
        s.add(() -> mc.gui.setScreen(new com.kittytalents.client.gui.KittyWhistleScreen()));
        s.add(() -> shot(mc, "kt_whistle"));
        s.add(() -> { mc.gui.setScreen(null); habitat(mc); });
        s.add(() -> openHabitat(mc));
        s.add(() -> {
            shot(mc, "kt_habitat");
            KittyTalents.LOGGER.info("[PortCheck] {} the Habitat screen shows its cat", mc.gui.screen() instanceof com.kittytalents.client.gui.KittyHabitatScreen h && h.showsCat() ? "PASS" : "FAIL");
        });
        s.add(() -> mc.gui.setScreen(new com.kittytalents.client.gui.VariantChartScreen()));
        s.add(() -> shot(mc, "kt_variant_chart"));
        s.add(() -> mc.gui.setScreen(new com.kittytalents.client.gui.FieldGuideScreen()));
        s.add(() -> shot(mc, "kt_field_guide"));
        s.add(() -> mc.gui.setScreen(null));
        s.add(() -> shot(mc, "kt_hud"));
        // Jade (-PwithJade): a working incubator under the crosshair, the countdown should differ between the two shots.
        s.add(() -> incubator(mc, true));
        s.add(() -> shot(mc, "kt_incubator_1"));
        s.add(() -> { });
        s.add(() -> { });
        s.add(() -> shot(mc, "kt_incubator_2"));
        s.add(() -> incubator(mc, false));
        s.add(() -> mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        s.add(() -> shot(mc, "kt_inventory"));
        s.add(() -> mc.gui.setScreen(new com.kittytalents.client.cinematics.KittyTalentsSettingsScreen(null)));
        s.add(() -> shot(mc, "kt_settings"));
        // As on a phone: the panel brings a movement pad.
        s.add(() -> { com.kittytalents.client.gui.PawPanel.pad = true; pawPanel(mc, null); });
        s.add(() -> { shot(mc, "kt_touch_phone"); pad(mc, "FORWARD"); });
        s.add(() -> {
            boolean ok = com.kittytalents.client.gui.PawPanel.isOpen() && mc.options.keyUp.isDown();
            KittyTalents.LOGGER.info("[PortCheck] {} phone: a tapped arrow keeps walking", ok ? "PASS" : "FAIL");
            com.kittytalents.client.gui.PawPanel.pad = false;
            com.kittytalents.client.gui.PawPanel.close();
        });
        s.add(() -> pawPanel(mc, null));
        s.add(() -> shot(mc, "kt_touch"));
        if (cat != null) {
            s.add(() -> pawPanel(mc, cat));
            s.add(() -> shot(mc, "kt_touch_twined"));
            s.add(() -> tapClose(mc));
            s.add(() -> {
                mc.gui.setScreen(null);
                var server = mc.getSingleplayerServer();
                if (server != null) server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                    if (player.level().getEntity(cat.getId()) instanceof TalentedCat c) {
                        c.snapTo(player.getX(), player.getY() + 3.0D, player.getZ(), player.getYRot(), 0.0F); // out of the crowd
                        com.kittytalents.entity.TwineManager.start(player, c);
                    }
                });
            });
            s.add(() -> { });
            s.add(() -> shot(mc, "kt_twine"));
            s.add(() -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            s.add(() -> shot(mc, "kt_twine_front")); // the cat's face
            s.add(() -> {
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                var server = mc.getSingleplayerServer();
                if (server != null) server.execute(() -> server.getPlayerList().getPlayers().get(0).setGameMode(net.minecraft.world.level.GameType.SURVIVAL));
            });
            s.add(() -> mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
            s.add(() -> { shot(mc, "kt_twine_inventory"); mc.gui.setScreen(null); }); // the cat in the player's place
            s.add(() -> sinkCat(mc, cat));
            for (int i = 0; i < 4; i++) s.add(() -> logSwim(mc));
            s.add(() -> shot(mc, "kt_twine_water"));
            s.add(() -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            s.add(() -> mc.options.keyShift.setDown(true)); // dive
            s.add(() -> { shot(mc, "kt_twine_water_eyes"); mc.options.keyShift.setDown(false); }); // blue, like the player's own view
            s.add(() -> {
                var server = mc.getSingleplayerServer();
                if (server != null) server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                    com.kittytalents.entity.TwineManager.endForPlayer(player, null);
                    for (var kind : com.kittytalents.core.HandsFree.Kind.values()) if (kind.item() != null) player.getInventory().add(new ItemStack(kind.item()));
                    if (player.level().getEntity(cat.getId()) instanceof TalentedCat c) c.carry(player);
                });
            });
            s.add(() -> { mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT); mc.options.keyUp.setDown(true); });
            s.add(() -> { shot(mc, "kt_carried"); mc.options.keyUp.setDown(false); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                com.kittytalents.client.gui.PawPanel.pad = true; pawPanel(mc, null); });
            s.add(() -> { shot(mc, "kt_panel_tools"); com.kittytalents.client.gui.PawPanel.pad = false; com.kittytalents.client.gui.PawPanel.close(); });
        }
        return s;
    }

    private static void pawPanel(Minecraft mc, TalentedCat cat) {
        mc.gui.setScreen(null);
        com.kittytalents.client.gui.PawPanel.preview = cat;
        if (!com.kittytalents.client.gui.PawPanel.isOpen()) com.kittytalents.client.gui.PawPanel.toggle();
    }

    private static void tap(Minecraft mc, double[] at) {
        var w = mc.getWindow();
        double x = at[0] * w.getScreenWidth() / w.getGuiScaledWidth(), y = at[1] * w.getScreenHeight() / w.getGuiScaledHeight();
        var left = new net.minecraft.client.input.MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0);
        mc.mouseHandler.onMove(w.handle(), x, y, 0, 0);
        mc.mouseHandler.onButton(w.handle(), left, 1);
        mc.mouseHandler.onButton(w.handle(), left, 0);
    }

    private static void pad(Minecraft mc, String cell) { tap(mc, com.kittytalents.client.gui.PawPanel.padCentre(cell)); }

    /** A Habitat with a cat in it, opened like a player does. Its portrait crashed 6.1.4 (a cat without an entity ID). */
    private static void habitat(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (server == null) return;
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            ServerLevel level = (ServerLevel) player.level();
            var pos = player.blockPosition().offset(2, 0, 0);
            level.setBlockAndUpdate(pos, com.kittytalents.registry.ModBlocks.KITTY_HABITAT.get().defaultBlockState());
            TalentedCat cat = ModEntities.TALENTED_CAT.get().create(level, EntitySpawnReason.COMMAND);
            cat.snapTo(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 0.0F, 0.0F);
            cat.tame(player);
            level.addFreshEntity(cat);
            boolean in = level.getBlockEntity(pos) instanceof com.kittytalents.block.KittyHabitatBlockEntity be && be.houseWorker(cat);
            KittyTalents.LOGGER.info("[PortCheck] {} a cat moved into the Habitat", in ? "PASS" : "FAIL");
        });
    }

    private static void openHabitat(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (server != null) server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            var pos = player.blockPosition().offset(2, 0, 0);
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
        });
    }

    /** Taps Close, the eighth button of a Twined cat without a gun (ninth in creative), through vanilla's own mouse handling. */
    private static void tapClose(Minecraft mc) {
        double[] at = com.kittytalents.client.gui.PawPanel.rowCentre(mc.player.isCreative() ? 9 : 8);
        tap(mc, at);
        com.kittytalents.KittyTalents.LOGGER.info("[PortCheck] {} tapping Close on the paw panel", com.kittytalents.client.gui.PawPanel.isOpen() ? "FAIL" : "PASS");
        com.kittytalents.client.gui.PawPanel.preview = null;
        com.kittytalents.client.gui.PawPanel.close();
    }
}
