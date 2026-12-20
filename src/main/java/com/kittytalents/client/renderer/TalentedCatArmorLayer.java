package com.kittytalents.client.renderer;

import com.kittytalents.client.model.KTCatModel;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.client.model.geom.EntityModelSet;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.Locale;

public class TalentedCatArmorLayer extends KTCatLayer {
    /** Helmet, chest and front-leg guards: a shell 0.3 px out from the skin. */
    private final KTCatModel outerArmorModel;
    /** Hind-leg guards (the "leggings" slot) sit a little tighter so they never overlap the chest shell. */
    private final KTCatModel innerArmorModel;
    private final KTCatModel feetArmorModel;
    private final KTCatModel headArmorModel;

    public TalentedCatArmorLayer(RenderLayerParent<TalentedCatRenderState, KTCatModel> parent, EntityModelSet models) {
        super(parent);
        this.outerArmorModel = new KTCatModel(models.bakeLayer(KTCatModel.ARMOR_OUTER));
        this.innerArmorModel = new KTCatModel(models.bakeLayer(KTCatModel.ARMOR_INNER));
        this.feetArmorModel = new KTCatModel(models.bakeLayer(KTCatModel.ARMOR_FEET));
        this.headArmorModel = new KTCatModel(models.bakeLayer(KTCatModel.ARMOR_HEAD));
    }

    @Override
    protected void render(PoseStack poseStack, KTBuffers buffer, int packedLight, TalentedCat cat, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (cat.isInvisible()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getCameraEntity() == cat && mc.options.getCameraType().isFirstPerson()) return;

        renderArmorPiece(poseStack, buffer, packedLight, cat, cat.getArmorSlotItem(1), EquipmentSlot.HEAD);
        renderArmorPiece(poseStack, buffer, packedLight, cat, cat.getArmorSlotItem(2), EquipmentSlot.CHEST);
        renderArmorPiece(poseStack, buffer, packedLight, cat, cat.getArmorSlotItem(3), EquipmentSlot.LEGS);
        renderArmorPiece(poseStack, buffer, packedLight, cat, cat.getArmorSlotItem(4), EquipmentSlot.FEET);
    }

    private void renderArmorPiece(PoseStack poseStack, KTBuffers buffer, int packedLight, TalentedCat cat, ItemStack stack, EquipmentSlot slot) {
        if (stack.isEmpty()) return;

        // Elytra on chest is handled by TalentedCatWingLayer with authentic wing folding & flaring
        if (slot == EquipmentSlot.CHEST && stack.is(Items.ELYTRA)) return;

        if (com.kittytalents.util.GearCompat.isArmor(stack)) {
            KTCatModel model = switch (slot) {
                case LEGS -> this.innerArmorModel;
                case FEET -> this.feetArmorModel;
                case HEAD -> this.headArmorModel;
                default -> this.outerArmorModel;
            };
            this.getParentModel().copyPoseTo(model);
            switch (slot) {
                case HEAD -> model.showOnly(model.head);
                case CHEST -> model.showOnly(model.body);
                case LEGS -> model.showOnly(model.leftHindLeg, model.rightHindLeg);
                default -> model.showOnly(model.leftFrontLeg, model.rightFrontLeg);
            }

            boolean isLeather = isLeatherArmor(stack);
            Identifier tex = getFelineArmorLocation(cat, stack, slot, null);

            if (isLeather) {
                int color = net.minecraft.world.item.component.DyedItemColor.getOrDefault(stack, 0xA06540); // undyed leather brown
                float r = (float)(color >> 16 & 255) / 255.0F;
                float g = (float)(color >> 8 & 255) / 255.0F;
                float b = (float)(color & 255) / 255.0F;
                renderModel(poseStack, buffer, packedLight, stack.hasFoil(), model, r, g, b, tex);

                Identifier overlayTex = getFelineArmorLocation(cat, stack, slot, "overlay");
                renderModel(poseStack, buffer, packedLight, false, model, 1.0F, 1.0F, 1.0F, overlayTex);
            } else {
                renderModel(poseStack, buffer, packedLight, stack.hasFoil(), model, 1.0F, 1.0F, 1.0F, tex);
            }
        } else if (slot == EquipmentSlot.HEAD && (stack.is(Items.CARVED_PUMPKIN) || stack.is(Items.SKELETON_SKULL) || stack.is(Items.WITHER_SKELETON_SKULL) || stack.is(Items.ZOMBIE_HEAD) || stack.is(Items.CREEPER_HEAD) || stack.is(Items.PIGLIN_HEAD))) {
            poseStack.pushPose();
            this.getParentModel().translateToAnchor(KTCatModel.Anchor.HEAD_TOP, poseStack);
            poseStack.translate(0.0D, -0.14D, 0.0D);
            poseStack.scale(0.55F, 0.55F, 0.55F);
            renderItem(poseStack, stack, ItemDisplayContext.HEAD, packedLight, cat);
            poseStack.popPose();
        }
    }

    private void renderModel(PoseStack poseStack, KTBuffers buffer, int packedLight, boolean hasFoil, KTCatModel model, float red, float green, float blue, Identifier texture) {
        int color = net.minecraft.util.ARGB.colorFromFloat(1.0F, red, green, blue);
        net.minecraft.client.renderer.rendertype.RenderType type = hasFoil
                ? net.minecraft.client.renderer.rendertype.RenderTypes.armorCutoutNoCullGlint(texture)
                : net.minecraft.client.renderer.rendertype.RenderTypes.armorCutoutNoCull(texture);
        model.renderToBuffer(poseStack, buffer.getBuffer(type), packedLight, OverlayTexture.NO_OVERLAY, color);
    }

    private Identifier getFelineArmorLocation(TalentedCat cat, ItemStack stack, EquipmentSlot slot, @Nullable String type) {
        if (com.kittytalents.util.GearCompat.isArmor(stack)) {
            // 26.x has no ArmorItem material: the item id names it (iron_helmet, golden_boots, ...).
            String material = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
            if ("overlay".equals(type) && material.contains("leather")) {
                return Identifier.fromNamespaceAndPath("kittytalents", "textures/models/armor/cat_armor_leather_overlay.png");
            }
            if (material.contains("netherite_diamond")) {
                return Identifier.fromNamespaceAndPath("kittytalents", "textures/models/armor/cat_armor_netherite_diamond.png");
            } else if (material.contains("netherite_emerald")) {
                return Identifier.fromNamespaceAndPath("kittytalents", "textures/models/armor/cat_armor_netherite_emerald.png");
            } else if (material.contains("netherite_gold")) {
                return Identifier.fromNamespaceAndPath("kittytalents", "textures/models/armor/cat_armor_netherite_gold.png");
            } else if (material.contains("netherite_iron")) {
                return Identifier.fromNamespaceAndPath("kittytalents", "textures/models/armor/cat_armor_netherite_iron.png");
            } else if (material.contains("netherite")) {
                return Identifier.fromNamespaceAndPath("kittytalents", "textures/models/armor/cat_armor_netherite.png");
            } else if (material.contains("diamond")) {
                return Identifier.fromNamespaceAndPath("kittytalents", "textures/models/armor/cat_armor_diamond.png");
            } else if (material.contains("gold")) {
                return Identifier.fromNamespaceAndPath("kittytalents", "textures/models/armor/cat_armor_golden.png");
            } else if (material.contains("iron")) {
                return Identifier.fromNamespaceAndPath("kittytalents", "textures/models/armor/cat_armor_iron.png");
            } else if (material.contains("chainmail")) {
                return Identifier.fromNamespaceAndPath("kittytalents", "textures/models/armor/cat_armor_chainmail.png");
            } else if (material.contains("turtle")) {
                return Identifier.fromNamespaceAndPath("kittytalents", "textures/models/armor/cat_armor_turtle.png");
            } else if (material.contains("leather")) {
                return Identifier.fromNamespaceAndPath("kittytalents", "textures/models/armor/cat_armor_leather.png");
            }
            return Identifier.fromNamespaceAndPath("kittytalents", "textures/models/armor/cat_armor_iron.png");
        }
        return Identifier.fromNamespaceAndPath("kittytalents", "textures/models/armor/cat_armor_iron.png");
    }

    private boolean isLeatherArmor(ItemStack stack) {
        return stack.has(net.minecraft.core.component.DataComponents.DYED_COLOR)
                || net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().contains("leather");
    }
}
