package com.kittytalents.client;

import com.kittytalents.client.renderer.CatArmorRecolor;
import com.kittytalents.client.renderer.CatArmorTextures;
import com.kittytalents.client.renderer.TalentedCatArmorLayer;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Modded armor and retextures: the hand-made iron cat texture is recoloured with the item armor's colours. */
public class CatArmorRecolorTest {
    /** 0xRRGGBB plus alpha to NativeImage's ABGR. */
    private static int abgr(int rgb, int alpha) {
        return (alpha << 24) | ((rgb & 0xFF) << 16) | (rgb & 0xFF00) | ((rgb >> 16) & 0xFF);
    }

    private static int rgbOf(int abgr) {
        return ((abgr & 0xFF) << 16) | (abgr & 0xFF00) | ((abgr >> 16) & 0xFF);
    }

    private static int[] solid(int count, int rgb) {
        int[] px = new int[count];
        java.util.Arrays.fill(px, abgr(rgb, 255));
        return px;
    }

    private static int[] ironTemplate() throws Exception {
        try (InputStream in = CatArmorRecolorTest.class.getResourceAsStream("/assets/kittytalents/textures/models/armor/cat_armor_iron.png")) {
            assertNotNull(in, "iron cat armor texture on the test classpath");
            BufferedImage img = ImageIO.read(in);
            int[] px = new int[img.getWidth() * img.getHeight()];
            for (int y = 0; y < img.getHeight(); y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    int argb = img.getRGB(x, y);
                    px[y * img.getWidth() + x] = abgr(argb & 0xFFFFFF, argb >>> 24);
                }
            }
            return px;
        }
    }

    @Test
    public void baseIsTheMostCommonColourAndAccentTheMostCommonOther() {
        int teal = 0x002A3A, bone = 0xC8C8A0;
        int[] px = new int[100];
        for (int i = 0; i < 100; i++) px[i] = abgr(i < 80 ? teal : bone, 255);
        CatArmorRecolor.Palette p = CatArmorRecolor.palette(px);
        assertEquals(teal, p.base());
        assertEquals(bone, p.accent());
    }

    @Test
    public void strayPixelsAreNoAccent() {
        int[] px = solid(200, 0x3060C0);
        px[0] = abgr(0xFF0000, 255);
        CatArmorRecolor.Palette p = CatArmorRecolor.palette(px);
        assertEquals(0x3060C0, p.base());
        assertTrue(lightness(p.accent()) > lightness(p.base()), "falls back to a light tint of the base");
    }

    @Test
    public void transparentTextureHasNoPalette() {
        assertNull(CatArmorRecolor.palette(new int[64 * 32]));
    }

    @Test
    public void recolourKeepsTheTemplateShapeAndTakesTheItemColours() throws Exception {
        int[] template = ironTemplate();
        int red = 0xB02020;
        int[] out = CatArmorRecolor.recolor(template, CatArmorRecolor.palette(solid(64, red)));
        assertEquals(template.length, out.length);
        int reddish = 0, opaque = 0;
        for (int i = 0; i < template.length; i++) {
            assertEquals(template[i] >>> 24, out[i] >>> 24, "alpha (the shape and its gaps) is kept");
            if ((out[i] >>> 24) == 0) continue;
            opaque++;
            int c = rgbOf(out[i]);
            int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
            if (r >= g && r >= b) reddish++;
        }
        assertTrue(reddish > opaque * 0.9, "the armor turns red: " + reddish + "/" + opaque);
    }

    @Test
    public void shadingIsKept() throws Exception {
        int[] template = ironTemplate();
        int[] out = CatArmorRecolor.recolor(template, CatArmorRecolor.palette(solid(64, 0x2050B0)));
        // Lighter template pixels stay lighter after recolouring (no studs: they take the accent).
        float darkest = 1, lightest = 0, darkestT = 1, lightestT = 0;
        int darkI = -1, lightI = -1;
        for (int i = 0; i < template.length; i++) {
            if ((template[i] >>> 24) == 0) continue;
            float l = lightness(rgbOf(template[i]));
            if (l < darkestT) { darkestT = l; darkI = i; }
            if (l > lightestT) { lightestT = l; lightI = i; }
        }
        darkest = lightness(rgbOf(out[darkI]));
        lightest = lightness(rgbOf(out[lightI]));
        assertTrue(lightest - darkest > 0.3F, "contrast kept: " + darkest + " .. " + lightest);
    }

    @Test
    public void greyArmorStaysGreySoDyeWorks() throws Exception {
        int[] out = CatArmorRecolor.recolor(ironTemplate(), CatArmorRecolor.palette(solid(64, 0xA0A0A0)));
        for (int p : out) {
            if ((p >>> 24) == 0) continue;
            int c = rgbOf(p);
            int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
            // The studs take the accent (a light grey here too).
            assertTrue(Math.abs(r - g) <= 2 && Math.abs(g - b) <= 2, Integer.toHexString(c));
        }
    }

    @Test
    public void paleArmorDoesNotTurnBlueAndGoldTrimIsTheAccent() throws Exception {
        // Like Aether's Valkyrie armor: blue-grey plates, a lot of near-white highlight, some gold trim.
        int[] px = new int[200];
        for (int i = 0; i < 200; i++) px[i] = abgr(i < 70 ? 0x708484 : i < 170 ? 0xF2FBFB : 0xDBA213, 255);
        CatArmorRecolor.Palette p = CatArmorRecolor.palette(px);
        assertEquals(0x708484, p.base(), "highlights are not the armor's colour");
        assertEquals(0xDBA213, p.accent(), "gold trim wins over white");
        // A near-white base keeps its faint tint when shaded instead of becoming a strong blue.
        int[] out = CatArmorRecolor.recolor(ironTemplate(), CatArmorRecolor.palette(solid(64, 0xF2FBFB)));
        for (int o : out) {
            if ((o >>> 24) == 0) continue;
            int c = rgbOf(o);
            int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
            if (Math.abs(r - g) > 40 || Math.abs(g - b) > 40) continue; // studs take the accent
            assertTrue(Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) <= 12, Integer.toHexString(c));
        }
    }

    @Test
    public void darkStrapsAreNotBlackBands() throws Exception {
        int[] out = CatArmorRecolor.recolor(ironTemplate(), CatArmorRecolor.palette(solid(64, 0xC0C0C0)));
        for (int o : out) {
            if ((o >>> 24) == 0) continue;
            assertTrue(lightness(rgbOf(o)) >= 0.3F, Integer.toHexString(rgbOf(o)));
        }
    }

    @Test
    public void onlyKnownMaterialsUseHandMadeCatTextures() {
        for (String m : new String[]{"iron", "minecraft:diamond", "leather", "turtle", "netherite",
                "advancednetherite:netherite_gold", "netherite_emerald"}) {
            assertTrue(TalentedCatArmorLayer.hasBespokeTexture(m), m);
        }
        for (String m : new String[]{"somemod:mystery", "copper", "mymod:diamond_plated", "create:cardboard", "steel"}) {
            assertFalse(TalentedCatArmorLayer.hasBespokeTexture(m), m);
        }
    }

    private static float lightness(int rgb) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        return (Math.max(r, Math.max(g, b)) + Math.min(r, Math.min(g, b))) / 510.0F;
    }

    /** Fabric names a mod's own pack after the mod: those files are not a retexture (they once were, so retextures never showed). */
    @Test
    public void onlyRealResourcePacksCountAsRetextures() {
        java.util.Set<String> mods = java.util.Set.of("kittytalents", "somemod");
        for (String id : new String[]{"vanilla", "fabric", "kittytalents", "somemod"}) {
            assertFalse(CatArmorTextures.isRetexturePack(id, mods::contains), id);
        }
        for (String id : new String[]{"file/My Pack.zip", "server/1", "somemod:fancy_armor", "somemod/resourcepacks/fancy"}) {
            assertTrue(CatArmorTextures.isRetexturePack(id, mods::contains), id);
        }
    }
}
