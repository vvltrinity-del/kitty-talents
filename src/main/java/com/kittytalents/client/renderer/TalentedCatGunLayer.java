package com.kittytalents.client.renderer;

import com.kittytalents.client.model.KTCatModel;
import com.kittytalents.compat.tacz.TacZCompat;
import com.kittytalents.entity.TalentedCat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * A TacZ firearm held in the cat's mouth (5.2): stub-safe when TacZ is absent on 26.3.
 */
public class TalentedCatGunLayer extends KTCatLayer {
    private static final float MOUTH_X = 0.0F;
    private static final float MOUTH_Y = 0.03F;
    private static final float MOUTH_Z = -0.09F;
    private static final float SCALE = 0.55F;

    public TalentedCatGunLayer(RenderLayerParent<TalentedCatRenderState, KTCatModel> parent) {
        super(parent);
    }

    @Override
    protected void render(PoseStack poseStack, KTBuffers buffer, int packedLight, TalentedCat cat,
                          float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        if (cat.isInvisible() || !cat.hasEquippedGun()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getCameraEntity() == cat && mc.options.getCameraType().isFirstPerson()) return;
        ItemStack gun = cat.getEquippedWeapon();
        if (gun.isEmpty() || !TacZCompat.isGun(gun)) return;

        poseStack.pushPose();
        this.getParentModel().translateToAnchor(KTCatModel.Anchor.MOUTH, poseStack);
        poseStack.translate(MOUTH_X, MOUTH_Y, MOUTH_Z);
        boolean posed = com.kittytalents.client.cinematics.GeckoLibReloadBridge.applyToGunAndRenderMag(
                poseStack, buffer, packedLight, cat, partialTicks);
        if (!posed) {
            int sinceShot = cat.ticksSinceShot();
            if (sinceShot >= 0 && sinceShot < 5) {
                float kick = Math.max(0.0F, Math.min(1.0F, 1.0F - (sinceShot + partialTicks) / 5.0F));
                poseStack.translate(0.0D, 0.0D, kick * 0.05D);
                poseStack.rotate(Axis.XP.rotationDegrees(kick * 10.0F));
            }
            if (cat.getReloadTicks() > 0) {
                poseStack.rotate(Axis.ZP.rotationDegrees(22.0F));
                poseStack.rotate(Axis.XP.rotationDegrees(-12.0F));
            }
        }
        poseStack.rotate(Axis.XP.rotationDegrees(-90.0F));
        poseStack.scale(SCALE, SCALE, SCALE);
        renderItem(poseStack, gun, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, packedLight, cat);
        poseStack.popPose();
    }
}
