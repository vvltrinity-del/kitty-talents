package com.kittytalents.client.renderer;

import java.util.HashMap;
import java.util.Map;

/**
 * Makes a cat armor texture for armor that has no hand-made one (modded materials, retextures) by recolouring a
 * hand-made cat armor texture (the template, plain iron) with the colours of the item's own armor texture.
 * <p>
 * The first armor generator re-laid the humanoid texture's faces onto the cat's shells. The cat faces are a fraction
 * of the size and a different shape (a helmet front 8x8 squashed into 5x4, a chestplate front 8x12 onto a 4x13
 * belly), so every modded set came out as smeared stripes covering the whole cat, without the trims, gaps and studs
 * the hand-made textures have. Recolouring keeps the template's shape and shading and takes only colour from the
 * item, so modded armor looks like the vanilla cat armor in that armor's colours:
 * <ul>
 *   <li><b>Base colour</b>: the most common colour of the item texture. The template's main plate tone becomes this
 *   colour; darker template pixels (seams, straps) get darker and lighter ones (edge highlights) lighter, at the base
 *   colour's hue.</li>
 *   <li><b>Accent colour</b>: the most common colour clearly unlike the base (a gem, bone trim, gold inlay), if there
 *   is enough of it; otherwise a light tint of the base. The template's gold studs become this colour.</li>
 * </ul>
 * Pixels are packed ints as NativeImage stores them: alpha in the top byte, then blue, green, red (ABGR). No Minecraft
 * classes, so it can be unit tested.
 */
public final class CatArmorRecolor {
    private CatArmorRecolor() {}

    /** Colours closer than this (RGB distance) to the base count as the base's family, not an accent. */
    private static final int ACCENT_DISTANCE = 120;
    /** An accent must cover at least this share of the item texture's opaque pixels (stray pixels don't count). */
    private static final float MIN_ACCENT_SHARE = 0.03F;

    /** Base and accent colour of an item texture, as 0xRRGGBB. */
    public record Palette(int base, int accent) {}

    /** An accent this colourful (RGB max minus min, 0-255) is a real trim colour like gold or a gem. */
    private static final int VIVID_CHROMA = 60;

    /** The palette of an item armor texture, or null when it has no opaque pixels. */
    public static Palette palette(int[] source) {
        int opaque = 0, mid = 0;
        Map<Integer, int[]> buckets = new HashMap<>();
        Map<Integer, int[]> midBuckets = new HashMap<>();
        for (int p : source) {
            if ((p >>> 24) < 128) continue;
            opaque++;
            addToBucket(buckets, p);
            // Near-white highlights and near-black outlines are shading, not the armor's colour.
            float l = luma(rgb(p));
            if (l > 0.08F && l < 0.92F) {
                mid++;
                addToBucket(midBuckets, p);
            }
        }
        if (opaque == 0) return null;
        int base = mid >= opaque / 4 ? mostCommon(midBuckets) : mostCommon(buckets);

        Map<Integer, int[]> others = new HashMap<>(), vivid = new HashMap<>();
        int otherCount = 0, vividCount = 0;
        for (int p : source) {
            if ((p >>> 24) < 128 || distance(rgb(p), base) <= ACCENT_DISTANCE) continue;
            otherCount++;
            addToBucket(others, p);
            if (chroma(rgb(p)) >= VIVID_CHROMA) {
                vividCount++;
                addToBucket(vivid, p);
            }
        }
        int minAccent = (int) Math.max(3, opaque * MIN_ACCENT_SHARE);
        int accent;
        if (vividCount >= minAccent) {
            // A gold trim or gem beats a plain white or black that only differs from the base by lightness.
            accent = mostCommon(vivid);
        } else if (otherCount >= minAccent) {
            accent = mostCommon(others);
        } else {
            float[] hsl = hsl(base);
            accent = fromHsl(hsl[0], hsl[1] * 0.6F, hsl[2] + (1.0F - hsl[2]) * 0.5F);
        }
        return new Palette(base, accent);
    }

    /**
     * Recolours {@code template} (ABGR) with {@code palette}; same size, same alpha. The template's gold studs take the
     * accent, everything else the base colour shaded like the template.
     */
    public static int[] recolor(int[] template, Palette palette) {
        // The template's main plate tone: the most common lightness among its non-accent pixels.
        int[] lightCounts = new int[101];
        float minL = 1.0F;
        float accentL = 0.0F;
        int accentN = 0;
        for (int p : template) {
            if ((p >>> 24) == 0) continue;
            float l = luma(rgb(p));
            if (isTemplateAccent(rgb(p))) {
                accentL += l;
                accentN++;
            } else {
                lightCounts[Math.round(l * 100)]++;
                minL = Math.min(minL, l);
            }
        }
        int mode = 0;
        for (int i = 1; i <= 100; i++) if (lightCounts[i] > lightCounts[mode]) mode = i;
        float plateL = Math.max(0.05F, mode / 100.0F);
        accentL = accentN > 0 ? accentL / accentN : 0.5F;

        int[] baseRgb = channels(palette.base());
        int[] accentRgb = channels(palette.accent());

        int[] out = new int[template.length];
        for (int i = 0; i < template.length; i++) {
            int p = template[i];
            int alpha = p >>> 24;
            if (alpha == 0) continue;
            int c = rgb(p);
            float l = luma(c);
            int color;
            if (isTemplateAccent(c)) {
                float f = l / Math.max(0.05F, accentL);
                color = pack(scale(accentRgb[0], f), scale(accentRgb[1], f), scale(accentRgb[2], f));
            } else if (l <= plateL) {
                // Shadows, seams and straps: the base colour scaled down, never below 45% of it. Scaling the RGB keeps
                // the base's own tint (HSL shading turned near-white armor bright blue) and the floor keeps the dark
                // straps of the template from becoming black bands across the cat.
                float f = 0.45F + 0.55F * (l / plateL);
                color = pack(scale(baseRgb[0], f), scale(baseRgb[1], f), scale(baseRgb[2], f));
            } else {
                // Highlights: toward white, at most a bit past halfway.
                float t = (l - plateL) / Math.max(0.01F, 1.0F - plateL) * 0.55F;
                color = pack(lerpWhite(baseRgb[0], t), lerpWhite(baseRgb[1], t), lerpWhite(baseRgb[2], t));
            }
            out[i] = (alpha << 24) | toAbgr(color);
        }
        return out;
    }

    /** The template's gold studs: saturated yellow-orange, not dark (the brown straps are shaded like the plates). */
    static boolean isTemplateAccent(int rgb) {
        float[] hsl = hsl(rgb);
        return hsl[1] >= 0.45F && hsl[0] >= 0.07F && hsl[0] <= 0.19F && hsl[2] > 0.3F;
    }

    // --- colour helpers (0xRRGGBB) ---

    /** ABGR pixel to 0xRRGGBB. */
    static int rgb(int abgr) {
        return ((abgr & 0xFF) << 16) | (abgr & 0xFF00) | ((abgr >> 16) & 0xFF);
    }

    private static int toAbgr(int rgb) {
        return ((rgb & 0xFF) << 16) | (rgb & 0xFF00) | ((rgb >> 16) & 0xFF);
    }

    private static int[] channels(int rgb) {
        return new int[]{(rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF};
    }

    private static int pack(int r, int g, int b) {
        return (r << 16) | (g << 8) | b;
    }

    private static int lerpWhite(int v, float t) {
        return Math.max(0, Math.min(255, Math.round(v + (255 - v) * t)));
    }

    private static int chroma(int rgb) {
        int[] c = channels(rgb);
        return Math.max(c[0], Math.max(c[1], c[2])) - Math.min(c[0], Math.min(c[1], c[2]));
    }

    private static int scale(int v, float f) {
        return Math.max(0, Math.min(255, Math.round(v * f)));
    }

    static float luma(int rgb) {
        int[] c = channels(rgb);
        return (0.299F * c[0] + 0.587F * c[1] + 0.114F * c[2]) / 255.0F;
    }

    private static int distance(int a, int b) {
        int[] x = channels(a), y = channels(b);
        int dr = x[0] - y[0], dg = x[1] - y[1], db = x[2] - y[2];
        return (int) Math.sqrt(dr * dr + dg * dg + db * db);
    }

    /** Groups colours into 8 levels per channel; each bucket keeps a count and channel sums. */
    private static void addToBucket(Map<Integer, int[]> buckets, int abgr) {
        int[] c = channels(rgb(abgr));
        int key = ((c[0] >> 5) << 6) | ((c[1] >> 5) << 3) | (c[2] >> 5);
        int[] b = buckets.computeIfAbsent(key, k -> new int[4]);
        b[0]++;
        b[1] += c[0];
        b[2] += c[1];
        b[3] += c[2];
    }

    /** Average colour of the fullest bucket (ties: the lower key, so the result is deterministic). */
    private static int mostCommon(Map<Integer, int[]> buckets) {
        int bestKey = -1;
        int[] best = null;
        for (Map.Entry<Integer, int[]> e : buckets.entrySet()) {
            int[] b = e.getValue();
            if (best == null || b[0] > best[0] || (b[0] == best[0] && e.getKey() < bestKey)) {
                best = b;
                bestKey = e.getKey();
            }
        }
        return pack(best[1] / best[0], best[2] / best[0], best[3] / best[0]);
    }

    /** {hue 0-1, saturation 0-1, lightness 0-1}. */
    static float[] hsl(int rgb) {
        int[] c = channels(rgb);
        float r = c[0] / 255.0F, g = c[1] / 255.0F, b = c[2] / 255.0F;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        float l = (max + min) / 2.0F;
        if (max == min) return new float[]{0.0F, 0.0F, l};
        float d = max - min;
        float s = l > 0.5F ? d / (2.0F - max - min) : d / (max + min);
        float h;
        if (max == r) h = (g - b) / d + (g < b ? 6 : 0);
        else if (max == g) h = (b - r) / d + 2;
        else h = (r - g) / d + 4;
        return new float[]{h / 6.0F, s, l};
    }

    static int fromHsl(float h, float s, float l) {
        l = Math.max(0.0F, Math.min(1.0F, l));
        s = Math.max(0.0F, Math.min(1.0F, s));
        if (s == 0) {
            int v = Math.round(l * 255);
            return pack(v, v, v);
        }
        float q = l < 0.5F ? l * (1 + s) : l + s - l * s;
        float p = 2 * l - q;
        return pack(Math.round(hue(p, q, h + 1 / 3.0F) * 255), Math.round(hue(p, q, h) * 255),
                Math.round(hue(p, q, h - 1 / 3.0F) * 255));
    }

    private static float hue(float p, float q, float t) {
        if (t < 0) t += 1;
        if (t > 1) t -= 1;
        if (t < 1 / 6.0F) return p + (q - p) * 6 * t;
        if (t < 1 / 2.0F) return q;
        if (t < 2 / 3.0F) return p + (q - p) * (2 / 3.0F - t) * 6;
        return p;
    }
}
