"""Report vanilla texture paths referenced by the mod that the 26.3 client assets don't have.

    python check_textures.py <file listing the client jar's assets/minecraft/textures/... entries>
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "src/main"
have = {line.strip() for line in open(sys.argv[1], encoding="utf-8")}
refs = set()
for p in ROOT.rglob("*"):
    if p.suffix not in (".java", ".json"):
        continue
    s = p.read_text(encoding="utf-8", errors="ignore")
    for m in re.finditer(r'(?:withDefaultNamespace\(|fromNamespaceAndPath\("minecraft",\s*|"minecraft:|parse\(")(textures/[\w/]+\.png)"', s):
        refs.add((m.group(1), p.name))
    # model JSON texture references like "minecraft:block/oak_planks"
    if p.suffix == ".json":
        for m in re.finditer(r'"minecraft:((?:block|item)/[\w/]+)"', s):
            refs.add((f"textures/{m.group(1)}.png", p.name))
missing = sorted((r, f) for r, f in refs if f"assets/minecraft/{r}" not in have)
for r, f in missing:
    print("MISSING", r, "in", f)
print(len(refs), "references checked,", len(missing), "missing")
