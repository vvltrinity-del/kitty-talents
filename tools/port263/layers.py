"""Cat render layers onto KTCatLayer (record-and-submit) for 26.3."""
import re
from pathlib import Path
from api import replace_calls

R = Path(__file__).resolve().parents[2] / "src/main/java/com/kittytalents/client/renderer"
FILES = ["TalentedCatArmorLayer", "TalentedCatCollarLayer", "TalentedCatWeaponLayer", "TalentedCatGunHarnessLayer",
         "TalentedCatPackLayer", "TalentedCatWingLayer", "TalentedCatAccessoryLayer"]


def color_args(m, a):
    # part.render(pose, vc, light, overlay, r, g, b, a) -> int ARGB colour
    if len(a) == 8:
        if a[4:] == ["1.0F", "1.0F", "1.0F", "1.0F"]:
            return f"{m.group(0)[:-1]}({a[0]}, {a[1]}, {a[2]}, {a[3]})"
        return f"{m.group(0)[:-1]}({a[0]}, {a[1]}, {a[2]}, {a[3]}, net.minecraft.util.ARGB.colorFromFloat({a[7]}, {a[4]}, {a[5]}, {a[6]}))"
    return None


for name in FILES:
    p = R / f"{name}.java"
    s = p.read_text(encoding="utf-8")
    s = s.replace("extends RenderLayer<TalentedCat, KTCatModel>", "extends KTCatLayer")
    s = s.replace("RenderLayerParent<TalentedCat, KTCatModel>", "RenderLayerParent<TalentedCatRenderState, KTCatModel>")
    s = re.sub(r"public void render\(PoseStack (\w+), MultiBufferSource (\w+),", r"protected void render(PoseStack \1, KTBuffers \2,", s)
    s = re.sub(r"\bMultiBufferSource\b", "KTBuffers", s)
    s = s.replace("import net.minecraft.client.renderer.KTBuffers;\n", "")
    s = s.replace("RenderType.entityCutoutNoCull(", "net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(")
    s = s.replace("RenderType.armorCutoutNoCull(", "net.minecraft.client.renderer.rendertype.RenderTypes.armorCutoutNoCull(")
    s = s.replace("RenderType.entityTranslucentEmissive(", "net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucentEmissive(")
    s = replace_calls(s, r"\.render(?=\(\w+, \w+, )\(", color_args)
    s = replace_calls(s, r"\.renderToBuffer\(", color_args)
    s = re.sub(r"(?:Minecraft\.getInstance\(\)|mc)\.getItemRenderer\(\)\.renderStatic\(\s*(\w+(?:\.get\(\))?),\s*(ItemDisplayContext\.\w+),\s*(\w+),\s*OverlayTexture\.NO_OVERLAY,\s*(\w+),\s*\w+,\s*cat\.level\(\),\s*cat\.getId\(\)\s*\)",
               r"renderItem(\4, \1, \2, \3, cat)", s)
    s = s.replace("LivingEntityRenderer.getOverlayCoords(cat, 0.0F)", "overlay(cat)")
    p.write_text(s, encoding="utf-8")
print("layers converted")
