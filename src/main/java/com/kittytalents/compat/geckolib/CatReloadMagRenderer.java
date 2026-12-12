package com.kittytalents.compat.geckolib;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoObjectRenderer;

/**
 * Renders the animated GeckoLib 4 3D tactical magazine bone cleanly inside {@code TalentedCatGunLayer}
 * during reload mag-eject and fresh-mag-slap phases.
 */
public final class CatReloadMagRenderer extends GeoObjectRenderer<CatReloadAnimatable> {
    public CatReloadMagRenderer(CatReloadGeoModel model) {
        super(model);
    }

    public void renderMagazineBone(PoseStack poseStack, CatReloadAnimatable animatable, GeoBone magBone,
                                   MultiBufferSource bufferSource, int packedLight) {
        if (magBone == null) return;
        if (magBone.getScaleX() <= 0.02F && magBone.getScaleY() <= 0.02F && magBone.getScaleZ() <= 0.02F) {
            return;
        }
        RenderType renderType = RenderType.entityCutoutNoCull(CatReloadGeoModel.TEXTURE);
        VertexConsumer buffer = bufferSource.getBuffer(renderType);
        this.animatable = animatable;
        poseStack.pushPose();
        renderRecursively(poseStack, animatable, magBone, renderType, bufferSource, buffer,
                true, 0.0F, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
    }
}
