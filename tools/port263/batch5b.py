"""Hand fixes for the remaining common-code errors (one replacement each, must match)."""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "src/main/java/com/kittytalents"


def edit(rel, pairs, regex=False):
    p = ROOT / rel
    s = p.read_text(encoding="utf-8")
    for a, b in pairs:
        if regex:
            s2 = re.sub(a, b, s)
            if s2 == s:
                raise SystemExit(f"{rel}: no match {a[:70]!r}")
            s = s2
        else:
            if a not in s:
                raise SystemExit(f"{rel}: missing {a[:70]!r}")
            s = s.replace(a, b)
    p.write_text(s, encoding="utf-8")


edit("talent/effect/TalentHelpers.java", [("static void aura(LivingEntity e, MobEffect effect,", "static void aura(LivingEntity e, net.minecraft.core.Holder<MobEffect> effect,")])
edit("talent/effect/TalentEngine.java", [("owner, event.getDistance());", "owner, (float) event.getDistance());")])
edit("util/CatFoodHelper.java", [
    ("FoodProperties props = stack.getItem().getFoodProperties(stack, null);", "FoodProperties props = stack.get(net.minecraft.core.component.DataComponents.FOOD);"),
    ("int nutrition = props.getNutrition();", "int nutrition = props.nutrition();"),
    ("float sat = props.getSaturationModifier() * nutrition * 2.0F;", "float sat = props.saturation();"),
])
edit("work/jobs/FisherJobGoal.java", [
    (".withParameter(LootContextParams.ORIGIN, pos.getCenter())", ".withParameter(LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(pos))"),
    ("LootTable table = sl.getServer().getLootData().getLootTable(BuiltInLootTables.FISHING);", "LootTable table = sl.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING);"),
])
edit("work/jobs/FarmerJobGoal.java", [
    (r"block instanceof StemGrownBlock", r"(block == net.minecraft.world.level.block.Blocks.PUMPKIN || block == net.minecraft.world.level.block.Blocks.MELON)"),
], regex=True)
edit("work/jobs/FarmerJobGoal.java", [(r"import net\.minecraft\.world\.level\.block\.StemGrownBlock;\n", "")], regex=True)
edit("block/TreatOvenBlockEntity.java", [
    ("ItemStack remainder = fuel.getCraftingRemainingItem();",
     "ItemStack remainder = fuel.getCraftingRemainder() == null ? ItemStack.EMPTY : fuel.getCraftingRemainder().create();"),
])
edit("compat/tacz/TacZCompat.java", [("cat.spawnAtLocation(remainder);", "if (cat.level() instanceof net.minecraft.server.level.ServerLevel sl) cat.spawnAtLocation(sl, remainder);")])
edit("combat/RolePromotions.java", [
    ("if (victim instanceof Player p && p.isBlocking()) p.disableShield(true);",
     "if (victim instanceof Player p && p.isBlocking() && p.getUseItem().has(net.minecraft.core.component.DataComponents.BLOCKS_ATTACKS)\n"
     "                && cat.level() instanceof net.minecraft.server.level.ServerLevel shieldLevel) {\n"
     "            p.getUseItem().get(net.minecraft.core.component.DataComponents.BLOCKS_ATTACKS).disable(shieldLevel, p, 5.0F, p.getUseItem());\n"
     "        }"),
])
edit("skin/CatSkins.java", [("breeds.add(b.asString().orElse(\"\"))", "breeds.add(b.getAsString())")])
edit("item/DeepFriedChickenItem.java", [(r"\.meat\(\)", "")], regex=True)
edit("item/DeepFriedChickenItem.java", [("meal.food().getNutrition()", "meal.food().nutrition()")])
print("batch5 done")
