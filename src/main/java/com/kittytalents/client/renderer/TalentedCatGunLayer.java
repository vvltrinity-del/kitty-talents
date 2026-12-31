package com.kittytalents.client.renderer;

import com.kittytalents.client.model.KTCatModel;
import com.kittytalents.compat.tacz.TacZCompat;
import com.kittytalents.entity.TalentedCat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * A TacZ firearm held in the cat's mouth (5.2; it used to ride a turret harness on the back): the grip between the
 * jaws and the barrel pointing where the cat looks, so it follows the head's yaw and pitch. Kicks back after a shot
 * and tilts while reloading. A tool, if equipped too, is holstered on the back ({@link TalentedCatWeaponLayer}).
 */
public class TalentedCatGunLayer extends RenderLayer<TalentedCat, KTCatModel> {
    /**
     * Where the gun's hand point (TacZ's third-person grip) sits, in blocks from the mouth anchor: centred, half a
     * pixel up and 1.5 px forward, so the grip is at the front of the muzzle, the barrel comes out of the mouth and a
     * rifle's stock stays inside the head (tuned with the render matrix on a rifle, pistol, LMG and sniper rifle).
     */
    private static final double UP = 0.02D, FORWARD = 0.09D;
    private static final float SCALE = 0.45F;

    public TalentedCatGunLayer(RenderLayerParent<TalentedCat, KTCatModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, TalentedCat cat,
                       float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (cat.isInvisible()) return;
        ItemStack weapon = cat.getEquippedWeapon();
        if (weapon.isEmpty() || !TacZCompat.isGun(weapon)) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.options.getCameraType().isFirstPerson() &&
                !com.kittytalents.client.gui.CatPortrait.drawing && (mc.getCameraEntity() == cat || com.kittytalents.client.twine.ClientTwineState.isTwinedWith(cat.getId()) && !com.kittytalents.client.twine.TwineMorph.cameraActive())) {
            return;
        }

        poseStack.pushPose();
        this.getParentModel().translateToAnchor(KTCatModel.Anchor.MOUTH, poseStack);
        // Undo the entity renderer's (-1, -1, 1) model flip so +Y is up and -Z forward (out of the muzzle).
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        poseStack.translate(0.0D, UP, -FORWARD);

        // GeckoLib 4 skeletal gun animations (smooth tactical reload + 3D magazine OR crisp recoil kick).
        // When no clip posed the gun (Cat Animations OFF, or recoil without GeckoLib), use the classic poses.
        boolean posed = com.kittytalents.client.cinematics.GeckoLibReloadBridge.applyToGunAndRenderMag(
                poseStack, buffer, packedLight, cat, partialTicks);
        if (!posed) {
            // Recoil: kicks back and the muzzle rises for 5 ticks after a shot.
            int sinceShot = cat.ticksSinceShot();
            if (sinceShot >= 0 && sinceShot < 5) {
                float kick = Math.max(0.0F, Math.min(1.0F, 1.0F - (sinceShot + partialTicks) / 5.0F));
                poseStack.translate(0.0D, 0.0D, kick * 0.05D);
                poseStack.mulPose(Axis.XP.rotationDegrees(kick * 10.0F));
            }
            // Reloading: rolled onto its side.
            if (TacZCompat.isReloading(cat)) {
                poseStack.mulPose(Axis.ZP.rotationDegrees(35.0F));
            }
        }

        poseStack.scale(SCALE, SCALE, SCALE);
        mc.getItemRenderer().renderStatic(weapon, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, packedLight,
                OverlayTexture.NO_OVERLAY, poseStack, buffer, cat.level(), cat.getId());
        poseStack.popPose();
    }
}
