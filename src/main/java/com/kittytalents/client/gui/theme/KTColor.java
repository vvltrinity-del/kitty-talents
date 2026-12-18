package com.kittytalents.client.gui.theme;

/** Minecraft 26.x draws GUI text and fills as ARGB; a colour without alpha (0xRRGGBB) would be invisible. */
public final class KTColor {
    private KTColor() {}

    /** Adds full alpha to a 0xRRGGBB colour; colours that already carry alpha are returned unchanged. */
    public static int argb(int color) {
        return (color & 0xFF000000) == 0 ? color | 0xFF000000 : color;
    }
}
