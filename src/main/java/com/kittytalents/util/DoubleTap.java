package com.kittytalents.util;

/** Two presses of a held key within a few ticks, like creative mode's double jump. */
public final class DoubleTap {
    private static final int WINDOW = 7;
    private int left;
    private boolean down;

    public void reset() {
        left = 0;
        down = false;
    }

    /** Call once per tick; true on the tick of the second press. */
    public boolean tick(boolean held) {
        if (left > 0) left--;
        boolean pressed = held && !down;
        down = held;
        if (!pressed) return false;
        boolean second = left > 0;
        left = second ? 0 : WINDOW;
        return second;
    }
}
