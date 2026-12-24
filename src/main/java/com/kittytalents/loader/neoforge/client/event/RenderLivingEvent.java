package com.kittytalents.loader.neoforge.client.event;

import com.kittytalents.loader.bus.api.Event;
import com.kittytalents.loader.bus.api.ICancellableEvent;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;

public class RenderLivingEvent extends Event {
    private final LivingEntity entity;
    private final float partialTick;
    private final PoseStack poseStack;
    private final MultiBufferSource multiBufferSource;
    private final int packedLight;

    public RenderLivingEvent(LivingEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource multiBufferSource, int packedLight) {
        this.entity = entity;
        this.partialTick = partialTick;
        this.poseStack = poseStack;
        this.multiBufferSource = multiBufferSource;
        this.packedLight = packedLight;
    }

    public LivingEntity getEntity() { return entity; }

    public float getPartialTick() { return partialTick; }

    public PoseStack getPoseStack() { return poseStack; }

    public MultiBufferSource getMultiBufferSource() { return multiBufferSource; }

    public int getPackedLight() { return packedLight; }

    public static class Pre extends RenderLivingEvent implements ICancellableEvent {
        public Pre(LivingEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource multiBufferSource, int packedLight) {
            super(entity, partialTick, poseStack, multiBufferSource, packedLight);
        }
    }

    public static class Post extends RenderLivingEvent {
        public Post(LivingEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource multiBufferSource, int packedLight) {
            super(entity, partialTick, poseStack, multiBufferSource, packedLight);
        }
    }
}
