package com.kittytalents.client.renderer;

import com.kittytalents.client.model.KTCatModel;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.registry.ModItems;
import com.kittytalents.talent.Talents;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.object.equipment.ElytraModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class TalentedCatWingLayer extends KTCatLayer {
    private final ElytraModel elytraModel;

    public TalentedCatWingLayer(RenderLayerParent<TalentedCatRenderState, KTCatModel> parent, EntityModelSet modelSet) {
        super(parent);
        this.elytraModel = new ElytraModel(modelSet.bakeLayer(ModelLayers.ELYTRA));
    }

    private boolean isAngelWings(TalentedCat cat) {
        if (cat.getEquippedAccessory().is(ModItems.ANGEL_WINGS.get())) return true;
        if (cat.isCosmeticsVisible()) {
            for (int i = 0; i < 3; i++) {
                if (cat.getCosmeticSlot(i).is(ModItems.ANGEL_WINGS.get())) return true;
            }
        }
        return false;
    }

    private boolean shouldRender(TalentedCat cat) {
        if (cat.isInvisible()) return false;
        if (cat.getTalentLevel(Talents.SKY_FELINE) > 0) return true;
        if (cat.getArmorSlotItem(2).is(Items.ELYTRA)) return true;
        return isAngelWings(cat);
    }

    /** Feathered wing models (4.0 Phase 2b); loaded on first use, rebuilt with the layer on resource reload. */
    private com.kittytalents.client.model.AccessoryModel angelWings, skyWings;
    private boolean loaded;

    @Override
    protected void render(PoseStack poseStack, KTBuffers buffer, int packedLight, TalentedCat cat, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getCameraEntity() == cat && mc.options.getCameraType().isFirstPerson()) return;
        if (!shouldRender(cat)) return;
        if (!loaded) {
            loaded = true;
            angelWings = com.kittytalents.client.model.AccessoryModel.load("angel_wings");
            skyWings = com.kittytalents.client.model.AccessoryModel.load("sky_feline_wings");
        }

        poseStack.pushPose();
        this.getParentModel().translateToAnchor(KTCatModel.Anchor.BACK, poseStack);
        com.kittytalents.client.model.AccessoryModel wings = isAngelWings(cat) ? angelWings
                : cat.getTalentLevel(Talents.SKY_FELINE) > 0 ? skyWings : null;
        if (wings != null) {
            wings.render(poseStack, buffer, packedLight, cat, limbSwingAmount, ageInTicks);
        } else {
            // A real Elytra in the chest slot keeps the vanilla elytra look.
            poseStack.scale(0.38F, 0.38F, 0.38F);
            // 26.x's ElytraModel animates from a humanoid render state; the cat shows it in its rest pose.
            this.elytraModel.resetPose();
            ItemStack chestItem = cat.getArmorSlotItem(2);
            net.minecraft.client.renderer.rendertype.RenderType type = chestItem.hasFoil()
                    ? net.minecraft.client.renderer.rendertype.RenderTypes.armorCutoutNoCullGlint(VANILLA_ELYTRA)
                    : net.minecraft.client.renderer.rendertype.RenderTypes.armorCutoutNoCull(VANILLA_ELYTRA);
            this.elytraModel.renderToBuffer(poseStack, buffer.getBuffer(type), packedLight, OverlayTexture.NO_OVERLAY, -1);
        }
        poseStack.popPose();
    }

    private static final Identifier VANILLA_ELYTRA = Identifier.withDefaultNamespace("textures/entity/equipment/wings/elytra.png");
}
