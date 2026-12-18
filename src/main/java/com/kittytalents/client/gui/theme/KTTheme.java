package com.kittytalents.client.gui.theme;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Kitty Talents UI theme (Phase 6): Minecraft wood and leather. The frame, title strip and tabs are tiled from the
 * game's own planks (dark oak / spruce, so resource packs restyle them too), corners are iron rivets, and the inset
 * panels are stitched leather (our own seamless tile in the leather item's palette; vanilla has no leather block).
 * Buttons stay stone like the reference mockups. All drawing is plain GuiGraphicsExtractor calls; nothing is cached.
 */
public final class KTTheme {
    private KTTheme() {}

    public static final Identifier STONE = mc("stone");
    public static final Identifier DARK_OAK = mc("dark_oak_planks");
    public static final Identifier SPRUCE = mc("spruce_planks");
    public static final Identifier LEATHER = Identifier.fromNamespaceAndPath("kittytalents", "textures/gui/leather.png");
    public static final int LEATHER_SIZE = 32;
    public static final int STITCH = 0xFFC9A26B;
    public static final Identifier IRON = mc("iron_block");
    public static final Identifier GOLD = mc("gold_block");
    public static final Identifier AMETHYST = mc("amethyst_block");
    public static final Identifier RED = mc("red_nether_bricks");

    // Text palette
    public static final int TEXT = 0xFFF2EEE6;
    public static final int TEXT_DIM = 0xFFA8A29E;
    public static final int TEXT_GOLD = 0xFFF0C75E;
    public static final int TEXT_DARK = 0xFF2B2006;
    public static final int GOLD_EDGE = 0xFFE0B04A;
    public static final int OUTLINE = 0xFF0B0B0C;

    private static Identifier mc(String block) {
        return Identifier.fromNamespaceAndPath("minecraft", "textures/block/" + block + ".png");
    }

    /** Tile a 16x16 block texture over a rectangle (manual tiling: texture wrap mode is not guaranteed). */
    public static void tile(GuiGraphicsExtractor g, Identifier tex, int x, int y, int w, int h) {
        tile(g, tex, 16, x, y, w, h);
    }

    /** Tiles the texture over the rectangle; 26.x batches GUI quads itself, so a blit per tile is cheap. */
    public static void tile(GuiGraphicsExtractor g, Identifier tex, int size, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) return;
        for (int yy = y; yy < y + h; yy += size) {
            int bh = Math.min(size, y + h - yy);
            for (int xx = x; xx < x + w; xx += size) {
                int bw = Math.min(size, x + w - xx);
                g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, tex, xx, yy, 0.0F, 0.0F, bw, bh, size, size);
            }
        }
    }

    private static void bevel(GuiGraphicsExtractor g, int x, int y, int w, int h, int light, int dark) {
        g.fill(x, y, x + w, y + 1, com.kittytalents.client.gui.theme.KTColor.argb(light));
        g.fill(x, y, x + 1, y + h, com.kittytalents.client.gui.theme.KTColor.argb(light));
        g.fill(x, y + h - 1, x + w, y + h, com.kittytalents.client.gui.theme.KTColor.argb(dark));
        g.fill(x + w - 1, y, x + w, y + h, com.kittytalents.client.gui.theme.KTColor.argb(dark));
    }

    public static void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.outline(x, y, w, h, color);
    }

    /** The main dark-oak frame with iron corner rivets. */
    public static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, com.kittytalents.client.gui.theme.KTColor.argb(OUTLINE));
        tile(g, DARK_OAK, x, y, w, h);
        g.fill(x, y, x + w, y + h, com.kittytalents.client.gui.theme.KTColor.argb(0x30000000));
        bevel(g, x, y, w, h, 0x66FFFFFF, 0x88000000);
        bevel(g, x + 1, y + 1, w - 2, h - 2, 0x22FFFFFF, 0x44000000);
        rivet(g, x - 2, y - 2);
        rivet(g, x + w - 6, y - 2);
        rivet(g, x - 2, y + h - 6);
        rivet(g, x + w - 6, y + h - 6);
    }

    private static void rivet(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x, y, x + 8, y + 8, com.kittytalents.client.gui.theme.KTColor.argb(OUTLINE));
        tile(g, IRON, x + 1, y + 1, 6, 6);
        g.fill(x + 1, y + 1, x + 7, y + 7, com.kittytalents.client.gui.theme.KTColor.argb(0x22000000));
        bevel(g, x + 1, y + 1, 6, 6, 0x88FFFFFF, 0x66000000);
    }

    /** A recessed stitched-leather sub-panel with small ornamental corners. */
    public static void inset(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, com.kittytalents.client.gui.theme.KTColor.argb(0xFF1A120C));
        tile(g, LEATHER, LEATHER_SIZE, x, y, w, h);
        g.fill(x, y, x + w, y + h, com.kittytalents.client.gui.theme.KTColor.argb(0x88140C08));
        bevel(g, x, y, w, h, 0x55000000, 0x22FFFFFF);
        stitch(g, x + 3, y + 3, w - 6, h - 6);
        int c = 0xFF8D8A84;
        corner(g, x + 2, y + 2, 1, 1, c);
        corner(g, x + w - 3, y + 2, -1, 1, c);
        corner(g, x + 2, y + h - 3, 1, -1, c);
        corner(g, x + w - 3, y + h - 3, -1, -1, c);
    }

    /** Dashed thread 3 px inside a leather panel's edge. */
    private static void stitch(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        for (int i = 0; i < w; i += 4) {
            g.fill(x + i, y, x + Math.min(i + 2, w), y + 1, STITCH);
            g.fill(x + i, y + h - 1, x + Math.min(i + 2, w), y + h, STITCH);
        }
        for (int i = 0; i < h; i += 4) {
            g.fill(x, y + i, x + 1, y + Math.min(i + 2, h), STITCH);
            g.fill(x + w - 1, y + i, x + w, y + Math.min(i + 2, h), STITCH);
        }
    }

    private static void corner(GuiGraphicsExtractor g, int x, int y, int dx, int dy, int color) {
        for (int i = 0; i < 4; i++) {
            g.fill(x + i * dx, y, x + i * dx + 1, y + 1, com.kittytalents.client.gui.theme.KTColor.argb(color));
            g.fill(x, y + i * dy, x + 1, y + i * dy + 1, com.kittytalents.client.gui.theme.KTColor.argb(color));
        }
    }

    /** A highlighted bordered box inside an inset (description, mastery). */
    public static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int border) {
        g.fill(x, y, x + w, y + h, com.kittytalents.client.gui.theme.KTColor.argb(0x66000000));
        outline(g, x, y, w, h, border);
    }

    /** Title strip: "TALENTED CAT — Section" with a small chevron ornament. */
    public static void titleBar(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, Component left) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, com.kittytalents.client.gui.theme.KTColor.argb(OUTLINE));
        tile(g, SPRUCE, x, y, w, h);
        g.fill(x, y, x + w, y + h, com.kittytalents.client.gui.theme.KTColor.argb(0x99000000));
        bevel(g, x, y, w, h, 0x33FFFFFF, 0x66000000);
        g.text(font, left, x + 8, y + (h - 8) / 2, com.kittytalents.client.gui.theme.KTColor.argb(TEXT_GOLD), true);
        int lx = x + 10 + font.width(left);
        for (int i = 0; i < 3; i++) g.fill(lx + 4 + i * 4, y + h / 2 - 1, lx + 6 + i * 4, y + h / 2 + 1, com.kittytalents.client.gui.theme.KTColor.argb(0xFF6B6760));
    }

    /** Centred title banner (block screens): spruce strip, gold text, diamond ornaments either side. */
    public static void banner(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, Component text) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, com.kittytalents.client.gui.theme.KTColor.argb(OUTLINE));
        tile(g, SPRUCE, x, y, w, h);
        g.fill(x, y, x + w, y + h, com.kittytalents.client.gui.theme.KTColor.argb(0x99000000));
        bevel(g, x, y, w, h, 0x33FFFFFF, 0x66000000);
        int tw = font.width(text);
        int tx = x + (w - tw) / 2, ty = y + (h - 8) / 2;
        g.text(font, text, tx, ty, com.kittytalents.client.gui.theme.KTColor.argb(TEXT_GOLD), true);
        int cy = y + h / 2;
        for (int side = -1; side <= 1; side += 2) {
            int ox = side < 0 ? tx - 9 : tx + tw + 5;
            g.fill(ox + 1, cy - 2, ox + 3, cy + 2, com.kittytalents.client.gui.theme.KTColor.argb(GOLD_EDGE));
            g.fill(ox, cy - 1, ox + 4, cy + 1, com.kittytalents.client.gui.theme.KTColor.argb(GOLD_EDGE));
            int lx0 = side < 0 ? x + 6 : ox + 7, lx1 = side < 0 ? ox - 3 : x + w - 6;
            if (lx1 > lx0) g.fill(lx0, cy, lx1, cy + 1, com.kittytalents.client.gui.theme.KTColor.argb(0x66E0B04A));
        }
    }

    /** A folder tab above the frame. Active tabs are lighter and gold-edged. */
    public static void tab(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, Component label, int color, boolean active, boolean hovered) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + (active ? 0 : 1), OUTLINE);
        tile(g, SPRUCE, x, y, w, h);
        g.fill(x, y, x + w, y + h, active ? 0x10000000 : (hovered ? 0x40000000 : 0x77000000));
        bevel(g, x, y, w, h, 0x44FFFFFF, active ? 0x00000000 : 0x66000000);
        if (active) {
            g.fill(x - 1, y - 1, x + w + 1, y, com.kittytalents.client.gui.theme.KTColor.argb(GOLD_EDGE));
            g.fill(x - 1, y - 1, x, y + h, com.kittytalents.client.gui.theme.KTColor.argb(GOLD_EDGE));
            g.fill(x + w, y - 1, x + w + 1, y + h, com.kittytalents.client.gui.theme.KTColor.argb(GOLD_EDGE));
        }
        g.centeredText(font, label, x + w / 2, y + (h - 8) / 2 + 1, com.kittytalents.client.gui.theme.KTColor.argb(active ? color : dim(color)));
    }

    /** Rank pips: filled gold squares for trained ranks, dark for untrained. */
    public static void pips(GuiGraphicsExtractor g, int x, int y, int filled, int max, int size, int gap) {
        for (int i = 0; i < max; i++) {
            int px = x + i * (size + gap);
            g.fill(px, y, px + size, y + size, com.kittytalents.client.gui.theme.KTColor.argb(OUTLINE));
            boolean on = i < filled;
            g.fill(px + 1, y + 1, px + size - 1, y + size - 1, com.kittytalents.client.gui.theme.KTColor.argb(on ? 0xFFE8B23A : 0xFF2E2C2A));
            if (on) g.fill(px + 1, y + 1, px + size - 1, y + 2, com.kittytalents.client.gui.theme.KTColor.argb(0xFFFFE08A));
        }
    }

    /** An item/equipment slot (18x18). */
    public static void slot(GuiGraphicsExtractor g, int x, int y, boolean highlight) {
        g.fill(x, y, x + 18, y + 18, com.kittytalents.client.gui.theme.KTColor.argb(OUTLINE));
        g.fill(x + 1, y + 1, x + 17, y + 17, com.kittytalents.client.gui.theme.KTColor.argb(0xFF2A2A2E));
        bevel(g, x + 1, y + 1, 16, 16, 0xFF151517, 0xFF55555A);
        if (highlight) outline(g, x, y, 18, 18, GOLD_EDGE);
    }

    /** A small coloured label badge (e.g. PASSIVE / RADAR / SYSTEM). Returns its width. */
    public static int badge(GuiGraphicsExtractor g, Font font, int x, int y, String text, int color) {
        int w = font.width(text) + 6;
        g.fill(x, y, x + w, y + 10, (color & 0x00FFFFFF) | 0x55000000);
        outline(g, x, y, w, 10, color);
        g.text(font, text, x + 3, y + 1, com.kittytalents.client.gui.theme.KTColor.argb(color), false);
        return w;
    }

    /** Filled circle (scanline fills). */
    public static void disc(GuiGraphicsExtractor g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.round(Math.sqrt((double) r * r - (double) dy * dy));
            g.fill(cx - dx, cy + dy, cx + dx, cy + dy + 1, com.kittytalents.client.gui.theme.KTColor.argb(color));
        }
    }

    /** Round portrait frame: outline, gold ring, dark leather-toned interior. */
    public static void roundFrame(GuiGraphicsExtractor g, int cx, int cy, int r) {
        disc(g, cx, cy, r + 3, OUTLINE);
        disc(g, cx, cy, r + 2, GOLD_EDGE);
        disc(g, cx, cy, r, 0xFF1A120C);
        disc(g, cx, cy, r - 2, 0xFF2A1D14);
    }

    /** Square portrait frame: iron-rivet wood border around a dark backdrop. */
    public static void portrait(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, com.kittytalents.client.gui.theme.KTColor.argb(OUTLINE));
        tile(g, DARK_OAK, x, y, w, h);
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, com.kittytalents.client.gui.theme.KTColor.argb(OUTLINE));
        g.fillGradient(x + 4, y + 4, x + w - 4, y + h - 4, com.kittytalents.client.gui.theme.KTColor.argb(0xFF2A1D14), com.kittytalents.client.gui.theme.KTColor.argb(0xFF120C08));
        rivet(g, x - 2, y - 2);
        rivet(g, x + w - 6, y - 2);
        rivet(g, x - 2, y + h - 6);
        rivet(g, x + w - 6, y + h - 6);
    }

    /** Horizontal bar (HP / XP / Energy). */
    public static void bar(GuiGraphicsExtractor g, int x, int y, int w, int h, float fraction, int color) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, com.kittytalents.client.gui.theme.KTColor.argb(OUTLINE));
        g.fill(x, y, x + w, y + h, com.kittytalents.client.gui.theme.KTColor.argb(0xFF2E2C2A));
        int fw = Math.round(w * Math.max(0F, Math.min(1F, fraction)));
        if (fw > 0) {
            g.fill(x, y, x + fw, y + h, com.kittytalents.client.gui.theme.KTColor.argb(color));
            g.fill(x, y, x + fw, y + 1, com.kittytalents.client.gui.theme.KTColor.argb(0x55FFFFFF));
        }
    }

    /** Small gold section header with a rule to the right. */
    public static void header(GuiGraphicsExtractor g, Font font, int x, int y, int w, Component text) {
        g.text(font, text, x, y, com.kittytalents.client.gui.theme.KTColor.argb(TEXT_GOLD), true);
        int lx = x + font.width(text) + 4;
        if (lx < x + w) g.fill(lx, y + 4, x + w, y + 5, com.kittytalents.client.gui.theme.KTColor.argb(0x66E0B04A));
    }

    /** HUD panel: thin dark-oak border around stitched leather, lighter than the screen frame. */
    public static void hudPanel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, com.kittytalents.client.gui.theme.KTColor.argb(OUTLINE));
        tile(g, DARK_OAK, x, y, w, h);
        bevel(g, x, y, w, h, 0x55FFFFFF, 0x88000000);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, com.kittytalents.client.gui.theme.KTColor.argb(0xFF1A120C));
        tile(g, LEATHER, LEATHER_SIZE, x + 3, y + 3, w - 6, h - 6);
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, com.kittytalents.client.gui.theme.KTColor.argb(0x99140C08));
    }

    public static int dim(int color) {
        int r = ((color >> 16) & 0xFF) * 3 / 5, gr = ((color >> 8) & 0xFF) * 3 / 5, b = (color & 0xFF) * 3 / 5;
        return 0xFF000000 | (r << 16) | (gr << 8) | b;
    }

    /**
     * The live entity standing with its feet at (footX, footY), {@code scale} pixels per block, turned toward the mouse
     * (1.20.1's InventoryScreen#renderEntityInInventoryFollowsMouse; 26.x draws it centred in a box).
     */
    public static void entityPreview(GuiGraphicsExtractor g, int footX, int footY, int scale, int mouseX, int mouseY,
                                     net.minecraft.world.entity.LivingEntity entity) {
        int h = Math.max(1, (int) (entity.getBbHeight() * scale));
        net.minecraft.client.gui.screens.inventory.InventoryScreen.extractEntityInInventoryFollowsMouse(
                g, footX - scale, footY - h, footX + scale, footY, scale, 0.0F, mouseX, mouseY, entity);
    }
}
