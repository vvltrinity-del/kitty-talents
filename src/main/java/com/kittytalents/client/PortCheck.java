package com.kittytalents.client;

import com.kittytalents.KittyTalents;
import com.kittytalents.client.gui.CatTalentScreen;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.inventory.CatTalentMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Developer check for the Minecraft 26.3 port, off unless the JVM runs with {@code -Dkittytalents.portCheck=true}
 * ({@code ./gradlew runClient -PtestWorld=<save> -PportCheck}). Once in a world it saves screenshots of the cats
 * nearby, every companion screen tab and the client-only screens to {@code run/screenshots/kt_*.png}, then quits.
 */
@Mod.EventBusSubscriber(modid = KittyTalents.MODID, value = Dist.CLIENT)
public final class PortCheck {
    private PortCheck() {}

    private static final boolean ENABLED = Boolean.getBoolean("kittytalents.portCheck");
    private static final int SETTLE = 200;
    private static final int STEP = 30;
    private static int ticks;
    private static List<Runnable> steps;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        if (!ENABLED) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        ticks++;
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

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1,
                msg -> KittyTalents.LOGGER.info("[PortCheck] saved {}", name));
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
                    if (mc.gui.screen() instanceof CatTalentScreen screen) screen.showTab(t);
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
        s.add(() -> mc.gui.setScreen(new com.kittytalents.client.gui.VariantChartScreen()));
        s.add(() -> shot(mc, "kt_variant_chart"));
        s.add(() -> mc.gui.setScreen(null));
        s.add(() -> shot(mc, "kt_hud"));
        return s;
    }
}
