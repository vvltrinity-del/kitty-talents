"""Hand edits to the armor, collar and wing layers."""
import re
from pathlib import Path

R = Path(__file__).resolve().parents[2] / "src/main/java/com/kittytalents/client/renderer"


def edit(name, pairs):
    p = R / f"{name}.java"
    s = p.read_text(encoding="utf-8")
    for a, b in pairs:
        if a not in s:
            raise SystemExit(f"{name}: missing {a[:80]!r}")
        s = s.replace(a, b)
    p.write_text(s, encoding="utf-8")


edit("TalentedCatArmorLayer", [
    ("        if (stack.getItem() instanceof ArmorItem) {", "        if (com.kittytalents.util.GearCompat.isArmor(stack)) {"),
    ("""                int color = 0xA06540; // Default undyed leather brown
                if (stack.getItem() instanceof DyeableLeatherItem dyeable && dyeable.hasCustomColor(stack)) {
                    color = dyeable.getColor(stack);
                } else if (com.kittytalents.util.ItemNbt.get(stack) != null && com.kittytalents.util.ItemNbt.get(stack).contains("display")) {
                    net.minecraft.nbt.CompoundTag display = com.kittytalents.util.ItemNbt.get(stack).getCompoundOrEmpty("display");
                    if (display.contains("color")) {
                        color = display.getIntOr("color", 0);
                    }
                }""", """                int color = net.minecraft.world.item.component.DyedItemColor.getOrDefault(stack, 0xA06540); // undyed leather brown"""),
    ("""        VertexConsumer vertexConsumer = ItemRenderer.getArmorFoilBuffer(buffer, net.minecraft.client.renderer.rendertype.RenderTypes.armorCutoutNoCull(texture), false, hasFoil);
        model.renderToBuffer(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY, net.minecraft.util.ARGB.colorFromFloat(1.0F, red, green, blue));""",
     """        int color = net.minecraft.util.ARGB.colorFromFloat(1.0F, red, green, blue);
        model.renderToBuffer(poseStack, buffer.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.armorCutoutNoCull(texture)), packedLight, OverlayTexture.NO_OVERLAY, color);
        if (hasFoil) {
            model.renderToBuffer(poseStack, buffer.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.armorEntityGlint()), packedLight, OverlayTexture.NO_OVERLAY, color);
        }"""),
    ("""        if (stack.getItem() instanceof ArmorItem armorItem) {
            String material = armorItem.getMaterial().getName().toLowerCase(Locale.ROOT);
            if (material.contains(":")) {
                material = material.substring(material.indexOf(':') + 1);
            }""", """        if (com.kittytalents.util.GearCompat.isArmor(stack)) {
            // 26.x has no ArmorItem material: the item id names it (iron_helmet, golden_boots, ...).
            String material = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);"""),
    ("""        if (stack.getItem() instanceof ArmorItem armorItem) {
            String mat = armorItem.getMaterial().getName().toLowerCase(Locale.ROOT);
            return mat.contains("leather");
        }
        return stack.getItem() instanceof DyeableLeatherItem;""", """        return stack.is(net.minecraft.tags.ItemTags.DYEABLE);"""),
])
p = R / "TalentedCatArmorLayer.java"
s = p.read_text(encoding="utf-8")
s = re.sub(r"import net\.minecraft\.world\.item\.(ArmorItem|DyeableLeatherItem);\n", "", s)
s = re.sub(r"import net\.minecraft\.client\.renderer\.entity\.ItemRenderer;\n", "", s)
p.write_text(s, encoding="utf-8")

edit("TalentedCatCollarLayer", [
    ("""        float[] color = cat.getCollarColor().getTextureDiffuseColors();""", """        int color = cat.getCollarColor().getTextureDiffuseColor();"""),
    ("""                LivingEntityRenderer.getOverlayCoords(cat, 0.0F), color[0], color[1], color[2], 1.0F);""", """                overlay(cat), color);"""),
])
p = R / "TalentedCatCollarLayer.java"
s = p.read_text(encoding="utf-8")
s = s.replace("overlay(cat), color[0], color[1], color[2], 1.0F);", "overlay(cat), color);")
p.write_text(s, encoding="utf-8")

edit("TalentedCatWingLayer", [
    ("    private final ElytraModel<TalentedCat> elytraModel;", "    private final ElytraModel elytraModel;"),
    ("        this.elytraModel = new ElytraModel<>(modelSet.bakeLayer(ModelLayers.ELYTRA));", "        this.elytraModel = new ElytraModel(modelSet.bakeLayer(ModelLayers.ELYTRA));"),
    ("""            this.getParentModel().copyPropertiesTo(this.elytraModel);
            this.elytraModel.setupAnim(cat, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            ItemStack chestItem = cat.getArmorSlotItem(2);
            VertexConsumer vc = ItemRenderer.getArmorFoilBuffer(buffer, net.minecraft.client.renderer.rendertype.RenderTypes.armorCutoutNoCull(VANILLA_ELYTRA), false, chestItem.hasFoil());
            this.elytraModel.renderToBuffer(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY);""",
     """            // 26.x's ElytraModel animates from a humanoid render state; the cat shows it in its rest pose.
            this.elytraModel.resetPose();
            ItemStack chestItem = cat.getArmorSlotItem(2);
            this.elytraModel.renderToBuffer(poseStack, buffer.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.armorCutoutNoCull(VANILLA_ELYTRA)), packedLight, OverlayTexture.NO_OVERLAY, -1);
            if (chestItem.hasFoil()) {
                this.elytraModel.renderToBuffer(poseStack, buffer.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.armorEntityGlint()), packedLight, OverlayTexture.NO_OVERLAY, -1);
            }"""),
    ("""Identifier.parse("textures/entity/elytra.png")""", """Identifier.withDefaultNamespace("textures/entity/equipment/wings/elytra.png")"""),
])
print("layers2 done")
