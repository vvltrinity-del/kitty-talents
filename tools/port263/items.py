"""Items to 26.3: appendHoverText, use(), useOn(), drops, cooldowns, collar colors, dye colors."""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "src/main/java/com/kittytalents"

HOVER = re.compile(r"public void appendHoverText\(ItemStack (\w+), @Nullable Level level, List<Component> tooltip, TooltipFlag (\w+)\)\s*\{")

for p in ROOT.rglob("*.java"):
    s = p.read_text(encoding="utf-8")
    t = s
    s = HOVER.sub(lambda m: (f"public void appendHoverText(ItemStack {m.group(1)}, Item.TooltipContext context, "
                             f"net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipOut, TooltipFlag {m.group(2)}) {{\n"
                             f"        Level level = context.level();\n"
                             f"        List<Component> tooltip = new com.kittytalents.util.TooltipList(tooltipOut);"), s)
    s = s.replace("super.appendHoverText(stack, level, tooltip, flag);", "super.appendHoverText(stack, context, display, tooltipOut, flag);")
    # Item#use returns InteractionResult now
    s = re.sub(r"public InteractionResult use\(Level (\w+), Player (\w+), InteractionHand (\w+)\)", r"public InteractionResult use(Level \1, Player \2, InteractionHand \3)", s)
    # drops: Player#drop(stack, thrownFromHand) gained a Prediction argument
    s = re.sub(r"\.drop\(([^;]+?), false, false\);", r".drop(\1, false, net.minecraft.util.Prediction.SERVER_ONLY);", s)
    # collar colour: Cat#setCollarColor is private; the collar is a data component
    s = re.sub(r"\b(\w+)\.setCollarColor\(", r"\1.setComponent(net.minecraft.core.component.DataComponents.CAT_COLLAR, ", s)
    # dye items carry their colour as a component
    s = re.sub(r"\b(\w+)\.getDyeColor\(\)", r"\1.getDefaultInstance().get(net.minecraft.core.component.DataComponents.DYE)", s)
    if s != t:
        if "Item.TooltipContext" in s and "import net.minecraft.world.item.Item;" not in s and "package com.kittytalents.item;" in s:
            s = s.replace("import net.minecraft.world.item.ItemStack;", "import net.minecraft.world.item.Item;\nimport net.minecraft.world.item.ItemStack;", 1)
        p.write_text(s, encoding="utf-8")
print("items.py done")
