package com.kittytalents.client.renderer;

import com.kittytalents.client.model.KTCatModel;
import com.kittytalents.entity.TalentedCat;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Base of the Talented Cat layers on Minecraft 26.x. Layers keep the 1.20.1 shape: {@link #render} gets the cat
 * and a {@link KTBuffers} to draw into; this class turns that into submitted work. Items go through
 * {@link #renderItem}, which uses 26.x's item render state.
 */
public abstract class KTCatLayer extends RenderLayer<TalentedCatRenderState, KTCatModel> {
    private SubmitNodeCollector collector;
    private int outline;
    private final ItemStackRenderState itemState = new ItemStackRenderState();

    protected KTCatLayer(RenderLayerParent<TalentedCatRenderState, KTCatModel> parent) {
        super(parent);
    }

    @Override
    public final void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int light, TalentedCatRenderState state, float yRot, float xRot) {
        TalentedCat cat = state.cat;
        if (cat == null) return;
        this.collector = submitNodeCollector;
        this.outline = state.outlineColor;
        KTBuffers buffers = new KTBuffers();
        try {
            render(poseStack, buffers, light, cat, state.walkAnimationPos, state.walkAnimationSpeed, state.partialTick, state.ageInTicks, yRot, xRot);
            buffers.submit(submitNodeCollector);
        } finally {
            this.collector = null;
        }
    }

    /** The 1.20.1 layer body. */
    protected abstract void render(PoseStack poseStack, KTBuffers buffers, int packedLight, TalentedCat cat, float limbSwing,
                                   float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch);

    /** Draws an item at the current pose (1.20.1's ItemRenderer#renderStatic). Only valid inside {@link #render}. */
    protected void renderItem(PoseStack poseStack, ItemStack stack, ItemDisplayContext context, int light, TalentedCat cat) {
        if (collector == null || stack.isEmpty()) return;
        Minecraft.getInstance().getItemModelResolver().updateForLiving(itemState, stack, context, cat);
        itemState.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, outline);
    }

    /** Overlay coords for a cat (red flash while hurt), 1.20.1's LivingEntityRenderer#getOverlayCoords(cat, 0). */
    protected static int overlay(TalentedCat cat) {
        return OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(cat.hurtTime > 0 || cat.deathTime > 0));
    }
}
