"""Data files from the 1.20.1 layout and formats to 1.21.1 / NeoForge. Usage: resources.py <src/main/resources>"""
import json, shutil, sys
from pathlib import Path

RES = Path(sys.argv[1])
DATA = RES / "data"
RENAMES = {"recipes": "recipe", "loot_tables": "loot_table", "advancements": "advancement", "structures": "structure", "forge": "neoforge"}
TAGS = {"items": "item", "blocks": "block", "entity_types": "entity_type", "fluids": "fluid"}

for ns in [d for d in DATA.iterdir() if d.is_dir()]:
    for old, new in RENAMES.items():
        if (ns / old).is_dir() and not (ns / new).exists(): shutil.move(str(ns / old), str(ns / new))
    for old, new in TAGS.items():
        if (ns / "tags" / old).is_dir() and not (ns / "tags" / new).exists(): shutil.move(str(ns / "tags" / old), str(ns / "tags" / new))


def stack(v):
    if isinstance(v, str): return {"id": v}
    return {("id" if k == "item" else k): x for k, x in v.items()}


def convert(o):
    """forge: ids -> neoforge: / c:, everywhere in a file."""
    if isinstance(o, dict): return {k: convert(v) for k, v in o.items()}
    if isinstance(o, list): return [convert(v) for v in o]
    if isinstance(o, str):
        if o in ("forge:mod_loaded", "forge:not", "forge:and", "forge:or", "forge:item_exists", "forge:tag_empty", "forge:add_spawns", "forge:add_features"): return "neo" + o
        if o.startswith("forge:"): return "c:" + o[6:]
        if o.startswith("#forge:"): return "#c:" + o[7:]
    return o


def recipe(j):
    if "conditions" in j: j = {"neoforge:conditions": j.pop("conditions"), **j}
    if "result" in j: j["result"] = stack(j["result"])
    for k in ("results", "outputs"):
        if k in j: j[k] = [stack(r) for r in j[k]]
    if j["type"].startswith("create:"):
        for a, b in (("processingTime", "processing_time"), ("heatRequirement", "heat_requirement")):
            if a in j: j[b] = j.pop(a)
    if j["type"] == "farmersdelight:cooking" and "container" in j: j["container"] = stack(j["container"])
    return j


def advancement(j):
    icon = j.get("display", {}).get("icon")
    if icon and "item" in icon: j["display"]["icon"] = stack(icon)
    return j


n = 0
for f in DATA.rglob("*.json"):
    parts = f.relative_to(DATA).parts
    j = old = json.loads(f.read_text(encoding="utf-8"))
    before = json.dumps(old)
    j = convert(j)
    if parts[1] == "recipe": j = recipe(j)
    if parts[1] == "advancement": j = advancement(j)
    if json.dumps(j) != before:
        f.write_text(json.dumps(j, indent=2, ensure_ascii=False) + "\n", encoding="utf-8"); n += 1
print(n, "files converted")
