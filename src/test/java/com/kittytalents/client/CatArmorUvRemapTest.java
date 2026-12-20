package com.kittytalents.client;

import com.kittytalents.client.renderer.CatArmorUvRemap;
import com.kittytalents.client.renderer.TalentedCatArmorLayer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Modded armor and retextures: humanoid armor textures are re-laid-out for the cat's armor shells. */
public class CatArmorUvRemapTest {
    private static final int RED = 0xFF0000FF, BLUE = 0xFFFF0000, GREEN = 0xFF00FF00;

    /** A 64x32 * scale humanoid texture with the helmet front red, chestplate back blue and leg fronts green. */
    private static int[] humanoid(int scale) {
        int w = 64 * scale, h = 32 * scale;
        int[] px = new int[w * h];
        fill(px, w, scale, 8, 8, 8, 8, RED);     // head north face
        fill(px, w, scale, 32, 20, 8, 12, BLUE); // torso south face
        fill(px, w, scale, 4, 20, 4, 12, GREEN); // leg north face
        return px;
    }

    private static void fill(int[] px, int w, int s, int x, int y, int fw, int fh, int color) {
        for (int yy = y * s; yy < (y + fh) * s; yy++) for (int xx = x * s; xx < (x + fw) * s; xx++) px[yy * w + xx] = color;
    }

    private static int at(CatArmorUvRemap.Result r, int x, int y) {
        return r.pixels()[y * r.width() + x];
    }

    @Test
    public void facesLandOnTheMatchingCatFaces() {
        for (int scale : new int[]{1, 2, 4}) {
            CatArmorUvRemap.Result r = CatArmorUvRemap.remap(humanoid(scale), 64 * scale, 32 * scale);
            assertEquals(64 * scale, r.width());
            assertEquals(32 * scale, r.height());
            int s = scale;
            // Cat helmet front: box (0,0) 5x4x5 -> north face at (5,5) size 5x4.
            assertEquals(RED, at(r, 5 * s, 5 * s));
            assertEquals(RED, at(r, 10 * s - 1, 9 * s - 1));
            // Cat back: body box (20,0) 4x13x6 -> south face at (36,6) size 4x13.
            assertEquals(BLUE, at(r, 36 * s, 6 * s));
            assertEquals(BLUE, at(r, 40 * s - 1, 19 * s - 1));
            // Hind legs (8,13) 2x6x2 and front legs (40,0) 2x10x2: north faces.
            assertEquals(GREEN, at(r, 10 * s, 15 * s));
            assertEquals(GREEN, at(r, 42 * s, 2 * s));
            // Faces that were empty in the source stay empty (cat side of the head).
            assertEquals(0, at(r, 0, 6 * s));
            assertEquals(CatArmorUvRemap.PART_HEAD | CatArmorUvRemap.PART_BODY
                    | CatArmorUvRemap.PART_HIND_LEGS | CatArmorUvRemap.PART_FRONT_LEGS, r.partMask());
        }
    }

    @Test
    public void emptyTextureReportsNoParts() {
        assertEquals(0, CatArmorUvRemap.remap(new int[64 * 32], 64, 32).partMask());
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
}
