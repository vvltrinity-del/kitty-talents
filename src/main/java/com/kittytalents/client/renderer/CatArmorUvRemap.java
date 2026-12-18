package com.kittytalents.client.renderer;

/**
 * Turns a humanoid armor texture (the 64x32 {@code *_layer_1/2.png} every armor item ships, at any resolution) into a
 * texture laid out for the cat's armor shells ({@link com.kittytalents.client.model.KTCatModel#createArmorLayer}).
 * <p>
 * Both models use Minecraft's box UV layout, so every cube face has a matching face on the other model: the helmet's
 * front becomes the cat helmet's front, the chestplate's back becomes the cat's back, and so on. Each face is resampled
 * to the cat face's size with a box filter (average colour of the covered pixels, kept only where at least half of
 * them are opaque), which keeps the armor's colours and its holes (a helmet's face opening) when shrinking.
 * <p>
 * Pure pixel maths on packed ints with alpha in the top byte; the order of the other three channels does not matter,
 * so it works on NativeImage's ABGR as well as ARGB. No Minecraft classes, so it can be unit tested.
 */
public final class CatArmorUvRemap {
    private CatArmorUvRemap() {}

    /** One box-UV cube in 64x32 texture units: texture offset (u, v) and cube size (w, h, d). */
    record Box(int u, int v, int w, int h, int d) {
        /** The six face rectangles {x, y, width, height} in the order of ModelPart.Cube's box UV. */
        int[][] faces() {
            return new int[][]{
                    {u + d, v, w, d},                 // top strip, first square
                    {u + d + w, v, w, d},             // top strip, second square
                    {u, v + d, d, h},                 // west side
                    {u + d, v + d, w, h},             // north (front)
                    {u + d + w, v + d, d, h},         // east side
                    {u + d + w + d, v + d, w, h}      // south (back)
            };
        }
    }

    // Humanoid armor layout (HumanoidModel#createMesh). Layer 1 carries helmet, chestplate and boots; layer 2 leggings.
    static final Box HUMAN_HEAD = new Box(0, 0, 8, 8, 8);
    static final Box HUMAN_HAT = new Box(32, 0, 8, 8, 8);
    static final Box HUMAN_TORSO = new Box(16, 16, 8, 12, 4);
    static final Box HUMAN_LEG = new Box(0, 16, 4, 12, 4);

    // Cat armor shells (KTCatModel#createMesh with Shell.ARMOR).
    static final Box CAT_HEAD = new Box(0, 0, 5, 4, 5);
    static final Box CAT_BODY = new Box(20, 0, 4, 13, 6);
    static final Box CAT_HIND_LEG = new Box(8, 13, 2, 6, 2);
    static final Box CAT_FRONT_LEG = new Box(40, 0, 2, 10, 2);

    /** Bits of {@link Result#partMask}: which cat parts received at least one opaque pixel. */
    public static final int PART_HEAD = 1, PART_BODY = 2, PART_HIND_LEGS = 4, PART_FRONT_LEGS = 8;

    /** The remapped image ({@code width x height} pixels, row-major) and which parts have anything on them. */
    public record Result(int[] pixels, int width, int height, int partMask) {}

    /**
     * @param src    the humanoid armor texture, row-major, alpha in the top byte
     * @param srcW   its width (64 at vanilla resolution, 128/256/... for HD packs)
     * @param srcH   its height
     * @return a cat-layout texture at the same pixel density as the source (64x32 for a 64x32 source)
     */
    public static Result remap(int[] src, int srcW, int srcH) {
        int scale = Math.max(1, Math.min(16, Math.round(srcW / 64.0F)));
        int outW = 64 * scale, outH = 32 * scale;
        int[] out = new int[outW * outH];
        float sx = srcW / 64.0F, sy = srcH / 32.0F;

        int mask = 0;
        if (copyBox(src, srcW, srcH, sx, sy, HUMAN_HEAD, out, outW, outH, scale, CAT_HEAD, false)) mask |= PART_HEAD;
        if (copyBox(src, srcW, srcH, sx, sy, HUMAN_HAT, out, outW, outH, scale, CAT_HEAD, true)) mask |= PART_HEAD;
        if (copyBox(src, srcW, srcH, sx, sy, HUMAN_TORSO, out, outW, outH, scale, CAT_BODY, false)) mask |= PART_BODY;
        if (copyBox(src, srcW, srcH, sx, sy, HUMAN_LEG, out, outW, outH, scale, CAT_HIND_LEG, false)) mask |= PART_HIND_LEGS;
        if (copyBox(src, srcW, srcH, sx, sy, HUMAN_LEG, out, outW, outH, scale, CAT_FRONT_LEG, false)) mask |= PART_FRONT_LEGS;
        return new Result(out, outW, outH, mask);
    }

    /** Resamples every face of {@code from} onto the same face of {@code to}. Returns whether any pixel was opaque. */
    private static boolean copyBox(int[] src, int srcW, int srcH, float sx, float sy, Box from,
                                   int[] out, int outW, int outH, int scale, Box to, boolean overlay) {
        int[][] fromFaces = from.faces(), toFaces = to.faces();
        boolean any = false;
        for (int f = 0; f < 6; f++) {
            int[] a = fromFaces[f], b = toFaces[f];
            // Source face in source pixels (float edges so non-power-of-two packs still line up).
            float fx0 = a[0] * sx, fy0 = a[1] * sy, fw = a[2] * sx, fh = a[3] * sy;
            int dx0 = b[0] * scale, dy0 = b[1] * scale, dw = b[2] * scale, dh = b[3] * scale;
            for (int y = 0; y < dh; y++) {
                int sy0 = clamp((int) Math.floor(fy0 + y * fh / dh), srcH);
                int sy1 = Math.max(sy0 + 1, clamp((int) Math.ceil(fy0 + (y + 1) * fh / dh), srcH + 1));
                for (int x = 0; x < dw; x++) {
                    int sx0 = clamp((int) Math.floor(fx0 + x * fw / dw), srcW);
                    int sx1 = Math.max(sx0 + 1, clamp((int) Math.ceil(fx0 + (x + 1) * fw / dw), srcW + 1));
                    int px = sample(src, srcW, srcH, sx0, sy0, sx1, sy1);
                    int ox = dx0 + x, oy = dy0 + y;
                    if (ox >= outW || oy >= outH) continue;
                    if ((px >>> 24) != 0) {
                        out[oy * outW + ox] = px;
                        any = true;
                    } else if (!overlay) {
                        out[oy * outW + ox] = 0;
                    }
                }
            }
        }
        return any;
    }

    private static int clamp(int v, int max) {
        return Math.max(0, Math.min(max - 1, v));
    }

    /** Box filter over [x0,x1) x [y0,y1): alpha-weighted mean colour, transparent unless half the block is opaque. */
    private static int sample(int[] src, int w, int h, int x0, int y0, int x1, int y1) {
        long c0 = 0, c1 = 0, c2 = 0, alphaSum = 0;
        int total = 0, opaque = 0;
        for (int y = y0; y < Math.min(y1, h); y++) {
            for (int x = x0; x < Math.min(x1, w); x++) {
                int p = src[y * w + x];
                int alpha = p >>> 24;
                total++;
                if (alpha == 0) continue;
                opaque++;
                alphaSum += alpha;
                c0 += (long) (p & 0xFF) * alpha;
                c1 += (long) ((p >> 8) & 0xFF) * alpha;
                c2 += (long) ((p >> 16) & 0xFF) * alpha;
            }
        }
        if (total == 0 || opaque * 2 < total) return 0;
        int alpha = (int) (alphaSum / opaque);
        int r0 = (int) (c0 / alphaSum), r1 = (int) (c1 / alphaSum), r2 = (int) (c2 / alphaSum);
        return (alpha << 24) | (r2 << 16) | (r1 << 8) | r0;
    }
}
