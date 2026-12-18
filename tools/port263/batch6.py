"""Cancelling event listeners -> boolean returns; last common-code fixes."""
import re
from pathlib import Path
from javautil import body_span

ROOT = Path(__file__).resolve().parents[2] / "src/main/java/com/kittytalents"


def to_cancelling(rel, method):
    p = ROOT / rel
    s = p.read_text(encoding="utf-8")
    m = re.search(r"public static void " + method + r"\(", s)
    if not m:
        raise SystemExit(f"{rel}: no {method}")
    o, c = body_span(s, m.start())
    body = s[o + 1:c]
    body = body.replace("event.setCanceled(true);", "cancel = true;")
    body = re.sub(r"\breturn;", "return cancel;", body)
    body = "\n        boolean cancel = false;" + body.rstrip() + "\n        return cancel;\n    "
    s = s[:m.start()] + "public static boolean " + method + s[m.end() - 1:o + 1] + body + s[c:]
    p.write_text(s, encoding="utf-8")


to_cancelling("combat/FelineCombatEngine.java", "onLivingAttack")
to_cancelling("combat/FelineCombatEngine.java", "onLivingFall")
to_cancelling("combat/RolePromotions.java", "onKnockback")
to_cancelling("combat/RolePromotions.java", "onDeath")


def edit(rel, pairs):
    p = ROOT / rel
    s = p.read_text(encoding="utf-8")
    for a, b in pairs:
        if a not in s:
            raise SystemExit(f"{rel}: missing {a[:70]!r}")
        s = s.replace(a, b)
    p.write_text(s, encoding="utf-8")


edit("compat/apotheosis/ApotheosisCompat.java", [
    ("""            Attribute attr = ForgeRegistries.ATTRIBUTES.getValue(Identifier.fromNamespaceAndPath("attributeslib", name));
            if (attr != null) {""", """            var attr = net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE.get(Identifier.fromNamespaceAndPath("attributeslib", name)).orElse(null);
            if (attr != null) {"""),
    ("""        Attribute attr = ForgeRegistries.ATTRIBUTES.getValue(Identifier.fromNamespaceAndPath("attributeslib", attributeName));
        if (attr != null && cat.getAttributes().hasAttribute(attr)) {""", """        var attr = net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE.get(Identifier.fromNamespaceAndPath("attributeslib", attributeName)).orElse(null);
        if (attr != null && cat.getAttributes().hasAttribute(attr)) {"""),
])
edit("core/KittyGuide.java", [
    ("Advancement adv = player.level().getServer().getAdvancements().getAdvancement(", "net.minecraft.advancements.AdvancementHolder adv = player.level().getServer().getAdvancements().get("),
])
edit("entity/ThrownToyEntity.java", [
    ("super(ModEntities.THROWN_TOY.get(), shooter, level);", "super(ModEntities.THROWN_TOY.get(), shooter, level, new net.minecraft.world.item.ItemStack(ModItems.YARN_BALL.get()));"),
    ("super(ModEntities.THROWN_TOY.get(), x, y, z, level);", "super(ModEntities.THROWN_TOY.get(), x, y, z, level, new net.minecraft.world.item.ItemStack(ModItems.YARN_BALL.get()));"),
])
p = ROOT / "entity/FelineHissProjectileEntity.java"
s = p.read_text(encoding="utf-8")
s = s.replace("super(ModEntities.FELINE_HISS_PROJECTILE.get(), shooter, level);",
              "super(ModEntities.FELINE_HISS_PROJECTILE.get(), shooter, level, new net.minecraft.world.item.ItemStack(getDefaultItemStatic()));")
s = s.replace("    @Override\n    protected Item getDefaultItem() {", "    private static Item getDefaultItemStatic() {\n        return net.minecraft.world.item.Items.GHAST_TEAR;\n    }\n\n    @Override\n    protected Item getDefaultItem() {", 1)
p.write_text(s, encoding="utf-8")

for rel in ["entity/TwineManager.java", "entity/TwineMoves.java"]:
    p = ROOT / rel
    s = p.read_text(encoding="utf-8")
    s = re.sub(r"(\w+)\.playNotifySound\(", r"com.kittytalents.util.Sided.notifySound(\1, ", s)
    p.write_text(s, encoding="utf-8")

edit("network/PacketTwineInput.java", [("cat.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);",
                                        "cat.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT);")])
edit("work/jobs/RancherJobGoal.java", [("""            List<ItemStack> woolDrops = sheep.onSheared(null, new ItemStack(Items.SHEARS), sl, sheep.blockPosition(), 0);
            sheep.setSheared(true);
            for (ItemStack w : woolDrops) {
                if (cat.getJobData().getFilter().matches(w)) {
                    WorkInventoryHelper.storeProducedItem(cat, w);
                }
            }
            sl.playSound(null, sheep, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.0F, 1.0F);""",
                                        """            // Wool drops next to the sheep; the item pickup above collects it on the next pass.
            sheep.shear(sl, SoundSource.PLAYERS, new ItemStack(Items.SHEARS));""")])
for rel in ["item/DeepFriedChickenItem.java"]:
    edit(rel, [(".alwaysEat()", ".alwaysEdible()")])
print("batch6 done")
