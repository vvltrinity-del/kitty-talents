package com.kittytalents.client.renderer;

import com.kittytalents.client.model.KTCatModel;
import com.kittytalents.entity.TalentedCat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class TalentedCatRenderer extends MobRenderer<TalentedCat, TalentedCatRenderState, KTCatModel> {
    public TalentedCatRenderer(EntityRendererProvider.Context context) {
        super(context, new KTCatModel(context.bakeLayer(KTCatModel.MAIN)), 0.4F);
        CatArmorTextures.setEquipmentAssets(context.getEquipmentAssets());
        this.addLayer(new TalentedCatArmorLayer(this, context.getModelSet()));
        this.addLayer(new TalentedCatCollarLayer(this, context.getModelSet()));
        this.addLayer(new TalentedCatWeaponLayer(this));
        this.addLayer(new TalentedCatGunLayer(this));
        this.addLayer(new TalentedCatPackLayer(this));
        this.addLayer(new TalentedCatWingLayer(this, context.getModelSet()));
        this.addLayer(new TalentedCatAccessoryLayer(this));
    }

    @Override
    public TalentedCatRenderState createRenderState() {
        return new TalentedCatRenderState();
    }

    @Override
    public void extractRenderState(TalentedCat cat, TalentedCatRenderState state, float partialTicks) {
        super.extractRenderState(cat, state, partialTicks);
        state.cat = cat;
        state.partialTick = partialTicks;
        // Glued to the head it sits on, also between two ticks.
        var carrier = cat.getCarrier();
        if (carrier != null) {
            var at = TalentedCat.headOf(carrier, partialTicks);
            state.x = at.x;
            state.y = at.y;
            state.z = at.z;
        }
        Minecraft mc = Minecraft.getInstance();
        state.hiddenFirstPerson = !com.kittytalents.client.gui.CatPortrait.drawing && (mc.options.getCameraType().isFirstPerson()
                && (mc.getCameraEntity() == cat || com.kittytalents.client.twine.ClientTwineState.isTwinedWith(cat.getId()) && !com.kittytalents.client.twine.TwineMorph.cameraActive())
                || mc.options.getCameraType().isFirstPerson() && carrier != null && carrier == mc.getCameraEntity() // its legs hung over the whole view
                || com.kittytalents.client.twine.TwineMorph.cameraInside(cat, partialTicks));
        // 4.0 Phase 7: a cat another player is Twined with says so.
        state.twiner = com.kittytalents.client.twine.TwineMarkers.enabled() && mc.player != null && mc.player.distanceToSqr(cat) < 48 * 48
                ? com.kittytalents.client.twine.TwineMarkers.twinerOf(cat.getUUID()) : null;
    }

    @Override
    public Identifier getTextureLocation(TalentedCatRenderState state) {
        TalentedCat cat = state.cat;
        if (cat == null) return com.kittytalents.skin.CatSkins.texture("", "tabby");
        return com.kittytalents.skin.CatSkins.texture(cat.getSkin(), cat.getCatVariant().getId());
    }

    @Override
    public void submit(TalentedCatRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.hiddenFirstPerson) return;
        super.submit(state, poseStack, collector, camera);
        if (state.twiner != null && state.cat != null) {
            com.kittytalents.client.twine.TwineMarkers.label(poseStack, collector,
                    Component.translatable("hud.kittytalents.twine_cat", state.twiner),
                    state.boundingBoxHeight + (state.cat.hasCustomName() ? 0.75F : 0.5F), state.lightCoords, camera);
        }
    }

    @Override
    protected void scale(TalentedCatRenderState state, PoseStack poseStack) {
        TalentedCat cat = state.cat;
        if (cat != null) {
            float scale = cat.getCatScale() * cat.getAgeScale(); // steed size x growth stage (kittens are small)
            poseStack.scale(scale, scale, scale);
            float[] pop = com.kittytalents.client.twine.TwineMorph.pop(cat, state.partialTick);
            if (pop != null) poseStack.scale(pop[0], pop[1], pop[0]);
        }
        super.scale(state, poseStack);
    }

    @Override
    protected void setupRotations(TalentedCatRenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
        super.setupRotations(state, poseStack, bodyRot, entityScale);
        TalentedCat cat = state.cat;
        if (cat == null) return;
        // Curled up asleep: roll onto the side like the vanilla cat renderer does.
        float lie = cat.getLieDownAmount(state.partialTick);
        if (lie > 0.0F && !cat.isIncapacitated()) {
            poseStack.translate(0.4F * lie, 0.15F * lie, 0.1F * lie);
            poseStack.rotate(Axis.ZP.rotationDegrees(Mth.rotLerp(lie, 0.0F, 90.0F)));
        }
        if (cat.isIncapacitated()) {
            poseStack.rotate(Axis.ZP.rotationDegrees(90.0F));
            poseStack.translate(0.1D, -0.2D, 0.0D);
        }
        com.kittytalents.client.cinematics.GeckoLibReloadBridge.applyEntityPose(cat, state.partialTick, poseStack);
    }
}
