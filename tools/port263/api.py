"""Second batch of mechanical 1.20.1 -> 26.3 API rewrites. Idempotent; run after rename.py."""
import re
from pathlib import Path
from rename import split_args

ROOT = Path(__file__).resolve().parents[2] / "src/main/java"


def replace_calls(s, pattern, fn):
    """Rewrite every call matching `pattern` (regex ending at the opening paren) with fn(args) -> str or None."""
    out, pos = [], 0
    for m in re.finditer(pattern, s):
        if m.start() < pos:
            continue
        args, end = split_args(s, m.end() - 1)
        new = fn(m, [a.strip() for a in args])
        out.append(s[pos:m.start()])
        out.append(s[m.start():end] if new is None else new)
        pos = end
    out.append(s[pos:])
    return "".join(out)


def fix(s):
    # InteractionResultHolder<ItemStack> is gone: Item#use returns InteractionResult.
    s = s.replace("InteractionResultHolder<ItemStack>", "InteractionResult")
    s = re.sub(r"\bInteractionResultHolder\b(?=\.)", "InteractionResult", s)
    holder = {"success": "SUCCESS", "sidedSuccess": "SUCCESS", "consume": "CONSUME", "pass": "PASS", "fail": "FAIL"}
    s = replace_calls(s, r"\bInteractionResult\.(success|sidedSuccess|consume|pass|fail)\(",
                      lambda m, a: "InteractionResult." + holder[m.group(1)])
    # ItemStack#isSameItemSameTags -> isSameItemSameComponents
    s = s.replace("ItemStack.isSameItemSameTags(", "ItemStack.isSameItemSameComponents(")
    # Entity#moveTo -> snapTo
    s = re.sub(r"(?<!getNavigation\(\))(?<!nav)\.moveTo\((?=[^;]*,[^;]*,[^;]*,[^;]*,)", ".snapTo(", s)
    # Entity#setMaxUpStep removed: step height is an attribute now
    s = replace_calls(s, r"\bsetMaxUpStep\(",
                      lambda m, a: f"getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT).setBaseValue({a[0]})")
    # ServerPlayer#serverLevel() -> level() typed ServerLevel
    s = re.sub(r"\.serverLevel\(\)", ".level()", s)
    # FoodProperties builder
    s = s.replace(".saturationMod(", ".saturationModifier(")
    s = re.sub(r"\.isNight\(\)", ".isDarkOutside()", s)
    s = re.sub(r"\.isDay\(\)", ".isBrightOutside()", s)
    return s


n = 0
for p in ROOT.rglob("*.java"):
    t = p.read_text(encoding="utf-8")
    u = fix(t)
    if u != t:
        p.write_text(u, encoding="utf-8")
        n += 1
print("api.py changed", n, "files")
