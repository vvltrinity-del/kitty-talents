"""Data and asset files to the Minecraft 26.x layout and formats."""
import json
import shutil
from pathlib import Path

RES = Path(__file__).resolve().parents[2] / "src/main/resources"
DATA = RES / "data"
ASSETS = RES / "assets/kittytalents"


def move_dir(src, dst):
    if src.exists():
        dst.parent.mkdir(parents=True, exist_ok=True)
        if dst.exists():
            for f in src.rglob("*"):
                if f.is_file():
                    t = dst / f.relative_to(src)
                    t.parent.mkdir(parents=True, exist_ok=True)
                    shutil.move(str(f), str(t))
            shutil.rmtree(src)
        else:
            shutil.move(str(src), str(dst))


def ingredient(v):
    """1.20.1 ingredient JSON -> 26.x ingredient (item id, #tag, or list of item ids)."""
    if isinstance(v, str):
        return v
    if isinstance(v, list):
        out = [ingredient(x) for x in v]
        if any(o.startswith("#") for o in out if isinstance(o, str)):
            return out[0]  # tags can't be mixed into an item list; keep the first alternative
        return out if len(out) > 1 else out[0]
    if "item" in v:
        return v["item"]
    if "tag" in v:
        return "#" + v["tag"]
    raise ValueError(v)


def result(v):
    if isinstance(v, str):
        return {"id": v}
    out = {"id": v.get("item", v.get("id"))}
    if v.get("count", 1) != 1:
        out["count"] = v["count"]
    return out


def convert_recipe(j):
    t = j["type"]
    if t in ("minecraft:crafting_shaped",):
        j["key"] = {k: ingredient(v) for k, v in j["key"].items()}
        j["result"] = result(j["result"])
    elif t == "minecraft:crafting_shapeless":
        j["ingredients"] = [ingredient(x) for x in j["ingredients"]]
        j["result"] = result(j["result"])
    elif t in ("minecraft:smelting", "minecraft:smoking", "minecraft:blasting", "minecraft:campfire_cooking"):
        j["ingredient"] = ingredient(j["ingredient"])
        j["result"] = result(j["result"])
    elif t == "minecraft:stonecutting":
        j["ingredient"] = ingredient(j["ingredient"])
        j["result"] = result(j["result"]) | ({"count": j.pop("count")} if "count" in j else {})
    elif t == "kittytalents:treat_baking":
        j["ingredients"] = [ingredient(x) for x in j["ingredients"]]
    elif t == "kittytalents:habitat_production":
        if "catalyst" in j:
            j["catalyst"] = ingredient(j["catalyst"])
    else:
        raise ValueError("unknown recipe type " + t)
    return j


def convert_advancement(j):
    d = j.get("display")
    if d:
        icon = d.get("icon")
        if icon and "item" in icon:
            d["icon"] = {"id": icon["item"]} | ({"count": icon["count"]} if "count" in icon else {})
        bg = d.get("background")
        if bg and bg.startswith("minecraft:textures/") and bg.endswith(".png"):
            d["background"] = "minecraft:" + bg[len("minecraft:textures/"):-len(".png")]
    return j


def convert_spawns(j):
    sp = j["spawners"]
    sp = sp if isinstance(sp, list) else [sp]
    j["spawners"] = [{"data": {"type": s["type"], "minCount": s["minCount"], "maxCount": s["maxCount"]}, "weight": s["weight"]} for s in sp]
    return j


def rewrite(path, fn):
    j = json.loads(path.read_text(encoding="utf-8"))
    path.write_text(json.dumps(fn(j), indent=2) + "\n", encoding="utf-8")


# --- folders renamed in 1.21
kt = DATA / "kittytalents"
shutil.rmtree(kt / "recipes/compat", ignore_errors=True)  # Create / Farmer's Delight recipes: no 26.3 versions targeted
shutil.rmtree(kt / "patchouli_books", ignore_errors=True)
shutil.rmtree(ASSETS / "patchouli_books", ignore_errors=True)
move_dir(kt / "recipes", kt / "recipe")
move_dir(kt / "loot_tables", kt / "loot_table")
move_dir(kt / "advancements", kt / "advancement")
move_dir(kt / "structures", kt / "structure")
move_dir(kt / "tags/items", kt / "tags/item")
move_dir(DATA / "curios/tags/items", DATA / "curios/tags/item")

for f in (kt / "recipe").rglob("*.json"):
    rewrite(f, convert_recipe)
for f in (kt / "advancement").rglob("*.json"):
    rewrite(f, convert_advancement)
for f in (kt / "forge/biome_modifier").glob("*.json"):
    rewrite(f, convert_spawns)

# --- item model definitions (assets/<ns>/items/<id>.json, required since 1.21.4)
items_dir = ASSETS / "items"
items_dir.mkdir(exist_ok=True)
for model in sorted((ASSETS / "models/item").glob("*.json")):
    name = model.stem
    j = json.loads(model.read_text(encoding="utf-8"))
    if j.get("parent") == "minecraft:builtin/entity":
        # 3D accessory item renderer is not ported: show the flat icon.
        model.write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": f"kittytalents:item/{name}"}}, indent=2) + "\n", encoding="utf-8")
    if j.get("parent") == "minecraft:item/template_spawn_egg":
        # Spawn eggs are per-mob textures in 26.x; use the vanilla cat egg's look.
        model.write_text(json.dumps({"parent": "minecraft:item/cat_spawn_egg"}, indent=2) + "\n", encoding="utf-8")
    (items_dir / f"{name}.json").write_text(json.dumps({"model": {"type": "minecraft:model", "model": f"kittytalents:item/{name}"}}, indent=2) + "\n", encoding="utf-8")
print("resources converted")
