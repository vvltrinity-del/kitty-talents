package com.kittytalents.client.gui.theme;

/** Turns a finger (or mouse) dragging a list into whole rows. A touchscreen has no wheel. */
public final class DragScroll {
    private double left;

    public void reset() { left = 0; }

    /** Rows to scroll towards the end of the list (negative: back to the start); what is left over is kept for the next move. */
    public int rows(double dragY, int rowHeight) {
        left -= dragY;
        int rows = (int) (left / rowHeight);
        left -= rows * rowHeight;
        return rows;
    }
}
