"""26.x needs every Item.Properties / BlockBehaviour.Properties to carry its registry id (setId). One-off."""
import re
from pathlib import Path

REG = Path(__file__).resolve().parents[2] / "src/main/java/com/kittytalents/registry"


def stmt_spans(s, register_var):
    for m in re.finditer(register_var + r'\.register\("([a-z0-9_/]+)"', s):
        end = s.index(";", m.end())
        yield m.group(1), m.start(), end


def patch(path, register_var, old, make_new):
    s = path.read_text(encoding="utf-8")
    out, pos = [], 0
    for name, a, b in stmt_spans(s, register_var):
        out.append(s[pos:a])
        out.append(s[a:b].replace(old, make_new(name, s[a:b])))
        pos = b
    out.append(s[pos:])
    path.write_text("".join(out), encoding="utf-8")


def item_props(name, stmt):
    base = f'new Item.Properties().setId(ITEMS.key("{name}"))'
    if "BlockItem(" in stmt or "ItemFoodBowl(" in stmt:
        base += ".useBlockDescriptionPrefix()"
    return base


patch(REG / "ModItems.java", "ITEMS", "new Item.Properties()", item_props)
patch(REG / "ModBlocks.java", "BLOCKS", "BlockBehaviour.Properties.of()",
      lambda name, stmt: f'BlockBehaviour.Properties.of().setId(BLOCKS.key("{name}"))')

p = REG / "ModItems.java"
s = p.read_text(encoding="utf-8")
s = s.replace("import net.minecraftforge.common.ForgeSpawnEggItem;\n", "import net.minecraft.world.item.SpawnEggItem;\n")
s = s.replace("""() -> new ForgeSpawnEggItem(ModEntities.TALENTED_CAT, 0xefd3a2, 0xd07c42, new Item.Properties().setId(ITEMS.key("talented_cat_spawn_egg"))));""",
              """() -> new SpawnEggItem(new Item.Properties().setId(ITEMS.key("talented_cat_spawn_egg")).spawnEgg(ModEntities.TALENTED_CAT.get())));""")
s = s.replace(".saturationMod(", ".saturationModifier(")
p.write_text(s, encoding="utf-8")
print("ids set")
