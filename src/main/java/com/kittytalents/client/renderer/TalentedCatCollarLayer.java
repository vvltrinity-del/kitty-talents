package com.kittytalents.client.renderer;

import com.kittytalents.client.model.KTCatModel;
import com.kittytalents.entity.TalentedCat;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;

/** Full-ring collar texture (tools/asset_gen/collar_texture.py; the vanilla one leaves the throat bare) on a slightly inflated copy of the cat rig, posed by copying bones (no second animation pass). */
public class TalentedCatCollarLayer extends KTCatLayer {
    private static final Identifier CAT_COLLAR_LOCATION = Identifier.fromNamespaceAndPath("kittytalents", "textures/entity/cat/collar.png");
    private final KTCatModel collarModel;

    public TalentedCatCollarLayer(RenderLayerParent<TalentedCatRenderState, KTCatModel> parent, EntityModelSet modelSet) {
        super(parent);
        this.collarModel = new KTCatModel(modelSet.bakeLayer(KTCatModel.COLLAR));
    }

    @Override
    protected void render(PoseStack poseStack, KTBuffers buffer, int packedLight, TalentedCat cat, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.getCameraEntity() == cat && mc.options.getCameraType().isFirstPerson()) return;
        if (!cat.isTame() || cat.isInvisible()) return;

        int color = cat.getCollarColor().getTextureDiffuseColor();
        this.getParentModel().copyPoseTo(this.collarModel);
        this.collarModel.renderToBuffer(poseStack, buffer.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(CAT_COLLAR_LOCATION)), packedLight, overlay(cat), color);
    }
}
