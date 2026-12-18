"""`CompoundTag tag = stack.getOrCreateTag();` + later edits -> a copy that is written back before every exit."""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "src/main/java/com/kittytalents"
DECL = re.compile(r"CompoundTag (\w+) = (\w+)\.getOrCreateTag\(\);")


def enclosing_end(s, pos):
    depth, j, n = 0, pos, len(s)
    while j < n:
        c = s[j]
        if c == "/" and s[j + 1] == "/":
            j = s.index("\n", j); continue
        if c == "/" and s[j + 1] == "*":
            j = s.index("*/", j + 2) + 2; continue
        if c in "\"'":
            q = c; j += 1
            while s[j] != q:
                j += 2 if s[j] == "\\" else 1
        elif c == "{":
            depth += 1
        elif c == "}":
            if depth == 0:
                return j
            depth -= 1
        j += 1
    raise ValueError


for p in ROOT.rglob("*.java"):
    s = p.read_text(encoding="utf-8")
    changed = False
    while True:
        m = DECL.search(s)
        if not m:
            break
        var, stack = m.group(1), m.group(2)
        save = f"com.kittytalents.util.ItemNbt.set({stack}, {var});"
        end = enclosing_end(s, m.end())
        region = s[m.end():end]
        region2 = re.sub(r"\breturn\b([^;]*);", lambda r: "{ " + save + " return" + r.group(1) + "; }", region)
        tail = "" if region2.rstrip().endswith("}") and "return" in region2.split("\n")[-3:][0] else ""
        if not re.search(r"return[^;]*;\s*\}\s*$", region2):
            region2 = region2.rstrip() + "\n        " + save + "\n    "
        s = s[:m.start()] + f"CompoundTag {var} = com.kittytalents.util.ItemNbt.get({stack});" + region2 + s[end:]
        changed = True
    if changed:
        p.write_text(s, encoding="utf-8")
        print("ported", p.name)
