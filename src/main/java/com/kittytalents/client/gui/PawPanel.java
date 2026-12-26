package com.kittytalents.client.gui;

import com.kittytalents.ability.CatAbilities;
import com.kittytalents.client.cinematics.CatEmoteScreen;
import com.kittytalents.client.cinematics.KittyTalentsSettingsScreen;
import com.kittytalents.client.gui.theme.KTButton;
import com.kittytalents.client.gui.theme.KTText;
import com.kittytalents.client.gui.theme.KTTheme;
import com.kittytalents.client.twine.ClientTwineState;
import com.kittytalents.client.twine.TwineInput;
import com.kittytalents.compat.curios.CuriosCompat;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.registry.ModItems;
import com.kittytalents.util.Android;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * The paw menu: tap buttons for everything that otherwise needs a key, for touchscreens. A small panel over the running
 * game, not a screen: a screen takes every key, so the player stood still while it was open (6.1.3 playtest). While Twined
 * it holds the cat's moves.
 * <p>
 * With the panel open the cursor is free, so the panel can be tapped, and keys work as always. Beside the panel the left
 * button (a finger) does what the captured mouse did: drag to look, tap to hit, hold still to mine. Other buttons are
 * passed on. F1 and any open screen put the panel aside.
 * <p>
 * Android launchers show their movement controls only while the game holds the mouse, and then a finger only turns the
 * view: the game never learns where it is. So there the mouse stays captured and the hotbar presses the buttons, as the
 * launcher turns a tap on slot n into the key n. A double tap on the same slot is their swap-hands key: once more.
 */
public final class PawPanel {
    private static final int W = 96, ROW = 21, HOLD_TICKS = 5, LEFT = InputConstants.MOUSE_BUTTON_LEFT;
    private static final List<KTButton> BUTTONS = new ArrayList<>();

    /** Buttons by hotbar slot, with the mouse captured. */
    public static boolean byHotbar = Android.is();
    private static int lastSlot = -1;

    private static boolean open;
    /** The cursor is free because of the panel. */
    private static boolean freed;
    private static Object builtFor;
    private static int px, py, ph, row, rows;

    /** The left button is down beside the panel. */
    private static boolean pressing;
    private static boolean moved, attacking;
    private static double pressX, pressY;
    private static int pressTicks, releaseIn;

    /** Screenshots only: show this cat's moves without a Twine session. */
    public static TalentedCat preview;

    private PawPanel() {}

    public static boolean isOpen() { return open; }

    public static void toggle() {
        if (open) close();
        else {
            open = true;
            lastSlot = -1;
        }
    }

    public static void close() { open = false; }

    /** Open, and nothing is in front of it. */
    private static boolean active(Minecraft mc) {
        return open && mc.level != null && mc.player != null && mc.gui.screen() == null && mc.gui.overlay() == null && !mc.gui.hud.isHidden();
    }

    // ------------------------------------------------------------------ buttons

    private record Contents(int width, int height, TalentedCat cat, List<String> abilities, boolean gun, boolean creative, boolean flying, int tools, boolean carrying) {}

    private static void layout(Minecraft mc, int width, int height) {
        TalentedCat cat = preview != null ? preview : ClientTwineState.activeCat(mc);
        Contents now = cat == null ? new Contents(width, height, null, List.of(), false, false, false, tools(mc), com.kittytalents.core.HandsFree.carriedBy(mc.player) != null)
                : new Contents(width, height, cat, java.util.Arrays.asList(cat.getAbilitySlot1(), cat.getAbilitySlot2(), cat.getAbilitySlot3(), cat.getAbilityUltimate()),
                cat.hasEquippedGun(), mc.player.isCreative(), cat.isTwineFlying(), 0, false);
        if (now.equals(builtFor)) return;
        builtFor = now;
        BUTTONS.clear();
        rows = 0;
        // Nine hotbar slots: with a tenth button Fly goes, as a double jump does the same.
        boolean fly = now.creative && !(byHotbar && now.gun);
        int count = cat != null ? 8 + (now.gun ? 1 : 0) + (fly ? 1 : 0) : 6 + Integer.bitCount(now.tools) + (CuriosCompat.isLoaded() ? 1 : 0);
        boolean curios = cat == null && CuriosCompat.isLoaded() && !(byHotbar && count > 9); // it has a key and a button of its own
        if (cat == null && CuriosCompat.isLoaded() && !curios) count--;
        boolean emotes = cat == null && !(byHotbar && count > 9);
        if (cat == null && !emotes) count--;
        row = Math.min(ROW, (height - 33) / count); // low windows: tighter rows instead of buttons off the screen
        px = width - W - 8;
        ph = 26 + count * row + 3;
        py = Math.max(2, (height - ph) / 2);
        if (cat != null) {
            ability(cat.getAbilitySlot1(), TwineInput.Tap.ABILITY_1);
            ability(cat.getAbilitySlot2(), TwineInput.Tap.ABILITY_2);
            ability(cat.getAbilitySlot3(), TwineInput.Tap.ABILITY_3);
            ability(cat.getAbilityUltimate(), TwineInput.Tap.ULTIMATE).style(KTButton.Style.GOLD);
            if (now.gun) add(KTText.t("touch.reload", "Reload"), () -> TwineInput.tap(TwineInput.Tap.RELOAD));
            add(KTText.t("touch.dodge", "Dodge"), () -> TwineInput.tap(TwineInput.Tap.DODGE));
            add(KTText.t("touch.synergy", "Team synergy"), () -> TwineInput.tap(TwineInput.Tap.SYNERGY));
            if (fly) add(now.flying ? KTText.t("touch.land", "Stop flying") : KTText.t("touch.fly", "Fly"), () -> TwineInput.tap(TwineInput.Tap.FLY));
            add(KTText.t("touch.untwine", "Untwine"), () -> TwineInput.tap(TwineInput.Tap.UNTWINE)).style(KTButton.Style.PURPLE);
        } else {
            add(KTText.t("touch.whistle", "Whistle"), () -> TwineInput.openWhistle(mc)).icon(new ItemStack(ModItems.KITTY_WHISTLE.get()));
            if (emotes) add(KTText.t("touch.emotes", "Emotes"), () -> mc.gui.setScreen(new CatEmoteScreen(null))).icon(new ItemStack(Items.CAKE));
            add(KTText.t("touch.twine", "Twine"), () -> TwineInput.tap(TwineInput.Tap.TWINE)).style(KTButton.Style.PURPLE);
            add(now.carrying ? KTText.t("touch.put_down", "Put down") : KTText.t("touch.carry", "Carry"), () -> TwineInput.tap(TwineInput.Tap.CARRY)).icon(new ItemStack(ModItems.CAT_CARRIER.get()));
            if ((now.tools & 1) != 0) add(KTText.t("touch.tracker", "Tracker"), () -> TwineInput.tap(TwineInput.Tap.TRACKER)).icon(new ItemStack(ModItems.KITTY_TRACKER.get()));
            if ((now.tools & 2) != 0) add(KTText.t("touch.orb", "Locator"), () -> TwineInput.tap(TwineInput.Tap.ORB)).icon(new ItemStack(ModItems.FELINE_LOCATOR_ORB.get()));
            if ((now.tools & 4) != 0) add(KTText.t("touch.treats", "Treats"), () -> TwineInput.tap(TwineInput.Tap.TREATS)).icon(new ItemStack(ModItems.TREAT_BAG.get()));
            if ((now.tools & 8) != 0) add(KTText.t("touch.clipboard", "Clipboard"), () -> TwineInput.tap(TwineInput.Tap.CLIPBOARD)).icon(new ItemStack(ModItems.KITTY_WORK_CLIPBOARD.get()));
            if (curios) add(KTText.t("touch.curios", "Curios"), CuriosCompat::openScreen);
            add(KTText.t("touch.settings", "Settings"), () -> mc.gui.setScreen(new KittyTalentsSettingsScreen(null)));
        }
        add(KTText.t("touch.close", "Close"), PawPanel::close).style(KTButton.Style.RED);
    }

    /** Which of the tools the player has on them. */
    private static int tools(Minecraft mc) {
        var kinds = com.kittytalents.core.HandsFree.Kind.values();
        int bits = 0;
        for (int i = 1; i < kinds.length; i++) if (!com.kittytalents.core.HandsFree.find(mc.player, kinds[i]).isEmpty()) bits |= 1 << i - 1;
        return bits;
    }

    private static KTButton add(Component label, Runnable action) {
        KTButton b = new KTButton(px + 6, py + 24 + rows++ * row, W - 12, row - 3, label, x -> action.run());
        BUTTONS.add(b);
        return b;
    }

    private static KTButton ability(String id, TwineInput.Tap tap) {
        var ability = id == null || id.isEmpty() ? null : CatAbilities.get(id);
        return add(ability == null ? KTText.t("touch.empty", "(empty)") : Component.literal(ability.getDisplayName()), () -> TwineInput.tap(tap))
                .enabled(ability != null);
    }

    /** The middle of the n-th button, from 1. For the client checks. */
    public static double[] rowCentre(int n) {
        return new double[]{px + W / 2.0D, py + 24 + (n - 1) * row + (row - 3) / 2.0D};
    }

    /** How many buttons it has now. For the client checks. */
    public static int rows() { return BUTTONS.size(); }

    // ------------------------------------------------------------------ drawing

    /** HUD layer. */
    public static void render(GuiGraphicsExtractor g, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (!active(mc)) return;
        layout(mc, g.guiWidth(), g.guiHeight());
        // Only now: the cursor's jump to where the finger came down must not turn the view.
        if (pressing) mc.mouseHandler.mouseGrabbed = true;
        int mouseX = pressing || byHotbar ? -1 : (int) mouseX(mc), mouseY = pressing || byHotbar ? -1 : (int) mouseY(mc);
        KTTheme.frame(g, px, py, W, ph);
        KTTheme.banner(g, mc.font, px + 5, py + 5, W - 10, 14, KTText.t("touch.title", "PAWS"));
        for (KTButton b : BUTTONS) b.extractRenderState(g, mouseX, mouseY, partialTick);
        if (byHotbar) for (int i = 0; i < BUTTONS.size(); i++) {
            String n = String.valueOf(i + 1);
            g.text(mc.font, n, px - 2 - mc.font.width(n), py + 24 + i * row + (row - 11) / 2, com.kittytalents.client.gui.theme.KTColor.argb(KTTheme.TEXT_GOLD), true);
            g.text(mc.font, n, g.guiWidth() / 2 - 88 + i * 20 + 1, g.guiHeight() - 21, com.kittytalents.client.gui.theme.KTColor.argb(KTTheme.TEXT_GOLD), true);
        }
    }

    private static double mouseX(Minecraft mc) {
        return mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
    }

    private static double mouseY(Minecraft mc) {
        return mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
    }

    // ------------------------------------------------------------------ input

    /** A mouse button (or finger) went down or up. True: the panel dealt with it, and vanilla must not capture the mouse. */
    public static boolean mouse(int button, boolean down) {
        Minecraft mc = Minecraft.getInstance();
        if (byHotbar || !active(mc)) return false;
        if (!down) {
            if (button != LEFT) key(button, false);
            else if (pressing) endPress(mc);
            return true;
        }
        double x = mouseX(mc), y = mouseY(mc);
        if (button != LEFT) {
            key(button, true);
        } else if (x >= px && x < px + W && y >= py && y < py + ph) {
            for (KTButton b : List.copyOf(BUTTONS)) if (b.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(x, y, new net.minecraft.client.input.MouseButtonInfo(LEFT, 0)), false)) break;
        } else {
            pressing = true;
            moved = attacking = false;
            pressTicks = 0;
            pressX = x;
            pressY = y;
        }
        return true;
    }

    private static void endPress(Minecraft mc) {
        watchMove(mc);
        letGo(mc);
        if (attacking) {
            key(LEFT, false);
        } else if (!moved) { // a tap: one hit
            key(LEFT, true);
            releaseIn = 2;
        }
        attacking = false;
    }

    private static void letGo(Minecraft mc) {
        if (!pressing) return;
        pressing = false;
        mc.mouseHandler.mouseGrabbed = false; // the cursor itself was never captured
    }

    private static void watchMove(Minecraft mc) {
        if (Math.abs(mouseX(mc) - pressX) > 4.0D || Math.abs(mouseY(mc) - pressY) > 4.0D) moved = true;
    }

    private static void key(int button, boolean down) {
        InputConstants.Key key = InputConstants.Type.MOUSE.getOrCreate(button);
        KeyMapping.set(key, down);
        if (down) KeyMapping.click(key);
    }

    /** Before the game reads its keys in a client tick: the hotbar keys press the buttons instead. */
    public static void readHotbar(Minecraft mc) {
        if (!byHotbar || !active(mc)) return;
        layout(mc, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
        for (int i = 0; i < mc.options.keyHotbarSlots.length; i++) {
            while (mc.options.keyHotbarSlots[i].consumeClick()) pressSlot(i);
        }
        while (mc.options.keySwapOffhand.consumeClick()) pressSlot(lastSlot);
    }

    private static void pressSlot(int slot) {
        lastSlot = slot;
        if (slot >= 0 && slot < BUTTONS.size() && BUTTONS.get(slot).active) BUTTONS.get(slot).onPress(null);
    }

    /** Every client tick. */
    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) open = false;
        if (releaseIn > 0 && --releaseIn == 0 && !attacking) key(LEFT, false);
        boolean active = active(mc) && !byHotbar;
        if (active) {
            if (pressing) {
                watchMove(mc);
                if (!attacking && !moved && ++pressTicks >= HOLD_TICKS) {
                    attacking = true;
                    key(LEFT, true);
                }
            } else if (mc.mouseHandler.isMouseGrabbed()) {
                mc.mouseHandler.releaseMouse();
            }
        } else {
            if (attacking) key(LEFT, false);
            attacking = false;
            letGo(mc);
            if (freed && mc.level != null && mc.gui.screen() == null && mc.gui.overlay() == null) mc.mouseHandler.grabMouse();
        }
        freed = active;
    }
}
