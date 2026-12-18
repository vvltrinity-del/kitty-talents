"""ItemStack NBT -> custom_data component (single-statement forms). Multi-statement tag edits are ported by hand."""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "src/main/java"
RECV = r"([A-Za-z_]\w*(?:\.get\w*\(\))?)"


def fix(s):
    # one-statement writes: stack.getOrCreateTag().putInt(...);  stack.getTag().remove(...);
    s = re.sub(RECV + r"\.(?:getOrCreateTag|getTag)\(\)\.((?:put\w*|remove)\([^;]*\));",
               r"com.kittytalents.util.ItemNbt.edit(\1, t -> t.\2);", s)
    s = re.sub(RECV + r"\.hasTag\(\)", r"com.kittytalents.util.ItemNbt.has(\1)", s)
    s = re.sub(RECV + r"\.getTag\(\)", r"com.kittytalents.util.ItemNbt.get(\1)", s)
    return s


for p in ROOT.rglob("*.java"):
    t = p.read_text(encoding="utf-8")
    u = fix(t)
    if u != t:
        p.write_text(u, encoding="utf-8")
        print(p.name)
