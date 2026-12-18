package com.kittytalents.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Stand-in for 1.20.1's MultiBufferSource in the cat layers. Minecraft 26.x defers drawing: layers submit work that
 * runs later, after the shared models have been re-posed for other cats. So geometry is recorded here, already
 * transformed by the layer's PoseStack at the time it was drawn, and handed to the collector as custom geometry
 * replayed with an identity pose. Layer code keeps its immediate-mode shape ({@code getBuffer(type)} then render).
 */
public final class KTBuffers {
    private final Map<RenderType, Recorder> recorders = new LinkedHashMap<>();

    public VertexConsumer getBuffer(RenderType type) {
        return recorders.computeIfAbsent(type, t -> new Recorder());
    }

    /** Submits everything recorded so far and starts over. */
    public void submit(SubmitNodeCollector collector) {
        PoseStack identity = new PoseStack();
        recorders.forEach((type, rec) -> {
            if (rec.size > 0) collector.submitCustomGeometry(identity, type, (pose, vc) -> rec.replay(vc));
        });
        recorders.clear();
    }

    /** Captures vertices (position, colour, uv, overlay, light, normal) in call order. */
    static final class Recorder implements VertexConsumer {
        private static final int STRIDE = 12;
        private float[] data = new float[STRIDE * 64];
        int size;

        private int cur() { return (size - 1) * STRIDE; }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            if ((size + 1) * STRIDE > data.length) data = java.util.Arrays.copyOf(data, data.length * 2);
            size++;
            int o = cur();
            data[o] = x; data[o + 1] = y; data[o + 2] = z;
            data[o + 3] = Float.intBitsToFloat(-1);
            data[o + 6] = Float.intBitsToFloat(0); data[o + 7] = Float.intBitsToFloat(0xF000F0);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return setColor((a & 255) << 24 | (r & 255) << 16 | (g & 255) << 8 | (b & 255));
        }

        @Override
        public VertexConsumer setColor(int color) {
            data[cur() + 3] = Float.intBitsToFloat(color);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            int o = cur(); data[o + 4] = u; data[o + 5] = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            data[cur() + 6] = Float.intBitsToFloat((v & 0xFFFF) << 16 | (u & 0xFFFF));
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            data[cur() + 7] = Float.intBitsToFloat((v & 0xFFFF) << 16 | (u & 0xFFFF));
            return this;
        }

        @Override
        public VertexConsumer setUv3(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            int o = cur(); data[o + 8] = x; data[o + 9] = y; data[o + 10] = z;
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            data[cur() + 11] = width;
            return this;
        }

        void replay(VertexConsumer vc) {
            for (int i = 0; i < size; i++) {
                int o = i * STRIDE;
                int overlay = Float.floatToRawIntBits(data[o + 6]);
                int light = Float.floatToRawIntBits(data[o + 7]);
                vc.addVertex(data[o], data[o + 1], data[o + 2])
                        .setColor(Float.floatToRawIntBits(data[o + 3]))
                        .setUv(data[o + 4], data[o + 5])
                        .setUv1(overlay & 0xFFFF, overlay >>> 16)
                        .setUv2(light & 0xFFFF, light >>> 16)
                        .setNormal(data[o + 8], data[o + 9], data[o + 10]);
            }
        }
    }
}
