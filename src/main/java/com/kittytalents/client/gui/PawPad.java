package com.kittytalents.client.gui;

import com.kittytalents.client.gui.theme.KTButton;
import com.kittytalents.client.gui.theme.KTText;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Movement controls that come with the {@link PawPanel} on a phone. An Android launcher tells the game where a finger is
 * only while the mouse is free, and that is exactly when it hides its own movement controls. Tap the menu or walk, pick
 * one. So the menu brings its own legs. (Third try. The first was a screen, which froze the player solid. The second put
 * the buttons on the hotbar, which was a shitty idea the moment Twine hid the hotbar.)
 * <p>
 * The launcher also follows a single finger, so nobody can hold an arrow and tap a button. Hence: drag on the pad to
 * steer, or tap an arrow to keep walking that way (tap it again, or the middle, to stop) and have the finger free.
 */
final class PawPad {
    enum Cell { SNEAK, FORWARD, JUMP, LEFT, STOP, RIGHT, SPRINT, BACK, USE }

    private static final int CELL_W = 42, CELL_H = 22, MARGIN = 8, TAP_TICKS = 4;
    static final int W = 3 * CELL_W, H = 3 * CELL_H;

    private static final List<KTButton> CELLS = new ArrayList<>();
    private static int top = -1;

    /** Where a tapped arrow keeps walking: right and forward, -1, 0 or 1. */
    private static int walkX, walkY;
    private static boolean sneak, sprint;

    /** The cell the finger came down on, or null. */
    private static Cell pressed;
    private static boolean steering;
    private static int steerX, steerY, ticks;

    /** Taps still to be played as one tick down, one tick up: two quick ones have to arrive as two (creative flight). */
    private static int jumps, uses;
    private static boolean jumpGap, useGap;

    /** Which keys are down because of the pad. */
    private static final boolean[] OURS = new boolean[8];

    private PawPad() {}

    static List<KTButton> cells(int width, int height) {
        int y = height - H - (MARGIN + W > width / 2 - 91 ? 44 : MARGIN); // above the hotbar and hearts if there is no room beside them
        if (y != top || CELLS.isEmpty()) {
            top = y;
            CELLS.clear();
            for (Cell c : Cell.values()) {
                CELLS.add(new KTButton(MARGIN + c.ordinal() % 3 * CELL_W, y + c.ordinal() / 3 * CELL_H, CELL_W - 2, CELL_H - 2, label(c), b -> { }));
            }
        }
        int x = steering ? steerX : walkX, f = steering ? steerY : walkY;
        for (Cell c : Cell.values()) {
            CELLS.get(c.ordinal()).selected(switch (c) {
                case FORWARD -> f > 0;
                case BACK -> f < 0;
                case LEFT -> x < 0;
                case RIGHT -> x > 0;
                case SNEAK -> sneak;
                case SPRINT -> sprint;
                case JUMP, USE -> pressed == c;
                case STOP -> false;
            });
        }
        return CELLS;
    }

    private static Component label(Cell c) {
        return switch (c) {
            case SNEAK -> KTText.t("touch.sneak", "Sneak");
            case JUMP -> KTText.t("touch.jump", "Jump");
            case SPRINT -> KTText.t("touch.run", "Run");
            case USE -> KTText.t("touch.use", "Use");
            case FORWARD -> Component.literal("▲");
            case BACK -> Component.literal("▼");
            case LEFT -> Component.literal("◀");
            case RIGHT -> Component.literal("▶");
            case STOP -> Component.literal("■");
        };
    }

    /** The middle of a cell. For the client checks. */
    static double[] centre(Cell c) {
        return new double[]{MARGIN + (c.ordinal() % 3 + 0.5D) * CELL_W, top + (c.ordinal() / 3 + 0.5D) * CELL_H};
    }

    /** A finger came down. True: on the pad. */
    static boolean press(double x, double y) {
        if (top < 0 || x < MARGIN || x >= MARGIN + W || y < top || y >= top + H) return false;
        pressed = Cell.values()[(int) ((y - top) / CELL_H) * 3 + (int) ((x - MARGIN) / CELL_W)];
        ticks = 0;
        steering = switch (pressed) {
            case FORWARD, BACK, LEFT, RIGHT, STOP -> true;
            default -> false;
        };
        if (steering) drag(x, y);
        else if (pressed == Cell.SNEAK) sneak = !sneak;
        else if (pressed == Cell.SPRINT) sprint = !sprint;
        return true;
    }

    static boolean isPressed() { return pressed != null; }

    /** Steers like a stick: the way the finger is from the middle, also past the pad's edge. */
    static void drag(double x, double y) {
        if (!steering) return;
        double dx = x - MARGIN - W / 2.0D, dy = y - top - H / 2.0D;
        steerX = Math.abs(dx) > CELL_W / 2.0D ? (int) Math.signum(dx) : 0;
        steerY = Math.abs(dy) > CELL_H / 2.0D ? (int) -Math.signum(dy) : 0;
    }

    static void release() {
        if (pressed == null) return;
        if (ticks <= TAP_TICKS) {
            if (pressed == Cell.JUMP) jumps++;
            if (pressed == Cell.USE) uses++;
        }
        if (steering) {
            boolean same = steerX == walkX && steerY == walkY;
            walkX = ticks <= TAP_TICKS && !same ? steerX : 0;
            walkY = ticks <= TAP_TICKS && !same ? steerY : 0;
        }
        pressed = null;
        steering = false;
    }

    static void reset() {
        pressed = null;
        steering = sneak = sprint = jumpGap = useGap = false;
        walkX = walkY = jumps = uses = 0;
    }

    /** Before the game reads its keys in a client tick. */
    static void holdKeys(Minecraft mc, boolean shown) {
        if (!shown) reset();
        if (pressed != null) ticks++;
        int x = steering ? steerX : walkX, f = steering ? steerY : walkY;
        boolean jump = pressed == Cell.JUMP && ticks > TAP_TICKS, use = pressed == Cell.USE && ticks > TAP_TICKS;
        if (jumpGap) jumpGap = false;
        else if (jumps > 0) { jumps--; jump = jumpGap = true; }
        if (useGap) useGap = false;
        else if (uses > 0) { uses--; use = useGap = true; }

        var o = mc.options;
        hold(0, o.keyUp, f > 0);
        hold(1, o.keyDown, f < 0);
        hold(2, o.keyLeft, x < 0);
        hold(3, o.keyRight, x > 0);
        hold(4, o.keyJump, jump);
        hold(5, o.keyShift, sneak);
        hold(6, o.keySprint, sprint);
        hold(7, o.keyUse, use);
    }

    /** Sneak and sprint can be set to "toggle", where another press lets go and a release does nothing. */
    private static void hold(int i, KeyMapping key, boolean want) {
        if (want && !key.isDown()) {
            key.setDown(true);
        } else if (!want && OURS[i]) {
            key.setDown(false);
            if (key.isDown()) key.setDown(true);
        }
        OURS[i] = want;
    }
}
