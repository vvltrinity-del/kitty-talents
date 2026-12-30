package com.kittytalents.client.renderer;

import com.kittytalents.KittyTalents;
import com.kittytalents.entity.TalentedCat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.kittytalents.client.model.KTCatModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class TalentedCatRenderer extends MobRenderer<TalentedCat, KTCatModel> {
    public TalentedCatRenderer(EntityRendererProvider.Context context) {
        super(context, new KTCatModel(context.bakeLayer(KTCatModel.MAIN)), 0.4F);
        this.addLayer(new TalentedCatArmorLayer(this, context.getModelSet()));
        this.addLayer(new TalentedCatCollarLayer(this, context.getModelSet()));
        this.addLayer(new TalentedCatWeaponLayer(this));
        this.addLayer(new TalentedCatGunLayer(this));
        this.addLayer(new TalentedCatPackLayer(this));
        this.addLayer(new TalentedCatWingLayer(this, context.getModelSet()));
        this.addLayer(new TalentedCatAccessoryLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(TalentedCat cat) {
        return com.kittytalents.skin.CatSkins.texture(cat.getSkin(), cat.getCatVariant().getId());
    }

    /** Glued to the head it sits on, also between two ticks. */
    @Override
    public net.minecraft.world.phys.Vec3 getRenderOffset(TalentedCat cat, float partialTicks) {
        var carrier = cat.getCarrier();
        return carrier == null ? super.getRenderOffset(cat, partialTicks) : TalentedCat.headOf(carrier, partialTicks).subtract(cat.getPosition(partialTicks));
    }

    @Override
    public void render(TalentedCat cat, float entityYaw, float partialTicks, PoseStack poseStack, net.minecraft.client.renderer.MultiBufferSource buffer, int packedLight) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        boolean isFirstPersonTwine = mc.options.getCameraType().isFirstPerson() &&
                (mc.getCameraEntity() == cat || com.kittytalents.client.twine.ClientTwineState.isTwinedWith(cat.getId()) && !com.kittytalents.client.twine.TwineMorph.cameraActive());
        if (!com.kittytalents.client.gui.CatPortrait.drawing && (isFirstPersonTwine || com.kittytalents.client.twine.TwineMorph.cameraInside(cat, partialTicks)
                || mc.options.getCameraType().isFirstPerson() && cat.isCarried() && cat.getCarrier() == mc.getCameraEntity() /* its legs hung over the whole view */)) {
            return;
        }

        super.render(cat, entityYaw, partialTicks, poseStack, buffer, packedLight);
        // 4.0 Phase 7: a cat another player is Twined with says so.
        if (com.kittytalents.client.twine.TwineMarkers.enabled()) {
            String twiner = com.kittytalents.client.twine.TwineMarkers.twinerOf(cat.getUUID());
            if (twiner != null && this.entityRenderDispatcher.distanceToSqr(cat) < 48 * 48) {
                com.kittytalents.client.twine.TwineMarkers.label(poseStack, buffer,
                        net.minecraft.network.chat.Component.translatable("hud.kittytalents.twine_cat", twiner),
                        cat.getBbHeight() + (cat.hasCustomName() ? 0.75F : 0.5F), packedLight);
            }
        }
    }

    @Override
    protected void scale(TalentedCat cat, PoseStack poseStack, float partialTickTime) {
        float scale = cat.getCatScale() * cat.getAgeScale(); // steed size x growth stage (kittens are small)
        poseStack.scale(scale, scale, scale);
        float[] pop = com.kittytalents.client.twine.TwineMorph.pop(cat, partialTickTime);
        if (pop != null) poseStack.scale(pop[0], pop[1], pop[0]);
        super.scale(cat, poseStack, partialTickTime);
    }

    @Override
    protected void setupRotations(TalentedCat cat, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTicks, float scale) {
        super.setupRotations(cat, poseStack, ageInTicks, rotationYaw, partialTicks, scale);
        // Curled up asleep: roll onto the side like the vanilla cat renderer does.
        float lie = cat.getLieDownAmount(partialTicks);
        if (lie > 0.0F && !cat.isIncapacitated()) {
            poseStack.translate(0.4F * lie, 0.15F * lie, 0.1F * lie);
            poseStack.mulPose(Axis.ZP.rotationDegrees(net.minecraft.util.Mth.rotLerp(lie, 0.0F, 90.0F)));
        }
        if (cat.isIncapacitated()) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
            poseStack.translate(0.1D, -0.2D, 0.0D);
        }
    }
}
