"""Mechanical 1.20.1 -> 26.3 renames for the Kitty Talents port. Safe to re-run (idempotent)."""
import re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "src"

IMPORTS = {
    "net.minecraft.resources.ResourceLocation": "net.minecraft.resources.Identifier",
    "net.minecraft.client.gui.GuiGraphics": "net.minecraft.client.gui.GuiGraphicsExtractor",
    "net.minecraft.world.entity.animal.Cat": "net.minecraft.world.entity.animal.feline.Cat",
    "net.minecraft.world.entity.animal.CatVariant": "net.minecraft.world.entity.animal.feline.CatVariant",
    "net.minecraft.world.entity.monster.Zombie": "net.minecraft.world.entity.monster.zombie.Zombie",
    "net.minecraft.world.entity.monster.Spider": "net.minecraft.world.entity.monster.spider.Spider",
    "net.minecraft.world.entity.npc.Villager": "net.minecraft.world.entity.npc.villager.Villager",
    "net.minecraft.world.entity.animal.Rabbit": "net.minecraft.world.entity.animal.rabbit.Rabbit",
    "net.minecraft.world.entity.animal.Wolf": "net.minecraft.world.entity.animal.wolf.Wolf",
    "net.minecraft.world.entity.animal.Sheep": "net.minecraft.world.entity.animal.sheep.Sheep",
    "net.minecraft.world.entity.animal.Pig": "net.minecraft.world.entity.animal.pig.Pig",
    "net.minecraft.world.entity.animal.MushroomCow": "net.minecraft.world.entity.animal.cow.MushroomCow",
    "net.minecraft.world.entity.animal.Cow": "net.minecraft.world.entity.animal.cow.Cow",
    "net.minecraft.world.entity.animal.Chicken": "net.minecraft.world.entity.animal.chicken.Chicken",
    "net.minecraft.world.entity.animal.AbstractFish": "net.minecraft.world.entity.animal.fish.AbstractFish",
    "net.minecraft.world.entity.projectile.ThrowableItemProjectile": "net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile",
    "net.minecraft.world.level.GameRules": "net.minecraft.world.level.gamerules.GameRules",
    "net.minecraft.client.renderer.RenderType": "net.minecraft.client.renderer.rendertype.RenderType",
    "net.minecraft.world.inventory.ClickType": "net.minecraft.world.inventory.ContainerInput",
    "net.minecraft.world.item.UseAnim": "net.minecraft.world.item.ItemUseAnimation",
    "net.minecraft.world.entity.MobSpawnType": "net.minecraft.world.entity.EntitySpawnReason",
    "net.minecraft.client.model.ElytraModel": "net.minecraft.client.model.object.equipment.ElytraModel",
    "net.minecraft.advancements.CriteriaTriggers": "net.minecraft.advancements.triggers.CriteriaTriggers",
    "net.minecraft.world.item.ArmorMaterials": "net.minecraft.world.item.equipment.ArmorMaterials",
    "net.minecraftforge.eventbus.api.SubscribeEvent": "net.minecraftforge.eventbus.api.listener.SubscribeEvent",
    "net.minecraftforge.eventbus.api.EventPriority": "net.minecraftforge.eventbus.api.listener.Priority",
    "net.minecraft.world.InteractionResultHolder": "net.minecraft.world.InteractionResult",
    "net.minecraft.world.level.block.state.properties.DirectionProperty": "net.minecraft.world.level.block.state.properties.EnumProperty",
}
WORDS = {
    "ResourceLocation": "Identifier",
    "GuiGraphics": "GuiGraphicsExtractor",
    "ClickType": "ContainerInput",
    "UseAnim": "ItemUseAnimation",
    "MobSpawnType": "EntitySpawnReason",
    "EventPriority": "Priority",
}
SUBS = [
    (r"\.isClientSide\b(?!\()", ".isClientSide()"),
    (r"\b(level\(\)|level|lvl|world|serverLevel|sl|this\.level)\.random\b", r"\1.getRandom()"),
    # GuiGraphicsExtractor method renames
    (r"\.drawCenteredString\(", ".centeredText("),
    (r"\.drawString\(", ".text("),
    (r"\.drawWordWrap\(", ".textWithWordWrap("),
    (r"\.renderItemDecorations\(", ".itemDecorations("),
    (r"\.renderFakeItem\(", ".fakeItem("),
    (r"\b(g|gfx|graphics|guiGraphics|gg|ctx)\.renderItem\(", r"\1.item("),
    (r"\b(g|gfx|graphics|guiGraphics|gg|ctx)\.renderTooltip\(", r"\1.setTooltipForNextFrame("),
    (r"\b(g|gfx|graphics|guiGraphics|gg|ctx)\.renderComponentTooltip\(", r"\1.setComponentTooltipForNextFrame("),
    (r"\.pose\(\)\.pushPose\(\)", ".pose().pushMatrix()"),
    (r"\.pose\(\)\.popPose\(\)", ".pose().popMatrix()"),
]


def split_args(s, i):
    """s[i] == '('. Return (args, end) where end is index after matching ')'."""
    depth, start, args, j, q = 0, i + 1, [], i, None
    while j < len(s):
        c = s[j]
        if q:
            if c == "\\": j += 1
            elif c == q: q = None
        elif c in "\"'": q = c
        elif c in "([{": depth += 1
        elif c in ")]}":
            depth -= 1
            if depth == 0:
                args.append(s[start:j]); return args, j + 1
        elif c == "," and depth == 1:
            args.append(s[start:j]); start = j + 1
        j += 1
    raise ValueError("unbalanced")


def fix_new_rl(s):
    out, pos = [], 0
    for m in re.finditer(r"new (?:ResourceLocation|Identifier)\(", s):
        if m.start() < pos: continue
        args, end = split_args(s, m.end() - 1)
        out.append(s[pos:m.start()])
        if len(args) == 2:
            out.append(f"Identifier.fromNamespaceAndPath({args[0].strip()}, {args[1].strip()})")
        else:
            out.append(f"Identifier.parse({args[0].strip()})")
        pos = end
    out.append(s[pos:])
    return "".join(out)


def process(text):
    for a, b in IMPORTS.items():
        text = re.sub(r"\bimport " + re.escape(a) + ";", f"import {b};", text)
    for a, b in WORDS.items():
        text = re.sub(r"(?<![\w.])" + a + r"\b", b, text)
        text = text.replace(f"import net.minecraft.client.gui.{b}Extractor;", "import net.minecraft.client.gui.GuiGraphicsExtractor;")
    text = text.replace("GuiGraphicsExtractorExtractor", "GuiGraphicsExtractor")
    text = fix_new_rl(text)
    for a, b in SUBS:
        text = re.sub(a, b, text)
    return text


EFFECTS = {"MOVEMENT_SPEED": "SPEED", "MOVEMENT_SLOWDOWN": "SLOWNESS", "DIG_SPEED": "HASTE", "DIG_SLOWDOWN": "MINING_FATIGUE",
           "DAMAGE_BOOST": "STRENGTH", "HEAL": "INSTANT_HEALTH", "HARM": "INSTANT_DAMAGE", "JUMP": "JUMP_BOOST",
           "CONFUSION": "NAUSEA", "DAMAGE_RESISTANCE": "RESISTANCE"}
CAT_SOUNDS = {"CAT_AMBIENT": "ambient", "CAT_STRAY_AMBIENT": "strayAmbient", "CAT_HISS": "hiss", "CAT_HURT": "hurt",
              "CAT_DEATH": "death", "CAT_EAT": "eat", "CAT_BEG_FOR_FOOD": "begForFood", "CAT_PURREOW": "purreow", "CAT_PURR": "purr"}


def fix_display_message(s):
    out, pos = [], 0
    for m in re.finditer(r"\.displayClientMessage\(", s):
        if m.start() < pos: continue
        args, end = split_args(s, m.end() - 1)
        out.append(s[pos:m.start()])
        if len(args) == 2 and args[1].strip() == "true":
            out.append(f".sendOverlayMessage({args[0].strip()})")
        elif len(args) == 2:
            out.append(f".sendSystemMessage({args[0].strip()})")
        else:
            out.append(s[m.start():end])
        pos = end
    out.append(s[pos:])
    return "".join(out)


HOLDER_SOUNDS = set(Path(__file__).with_name("holder_sounds.txt").read_text().split())


def process2(text):
    text = re.sub(r"\bSoundEvents\.([A-Z_0-9]+)\b(?!\.value\(\))", lambda m: m.group(0) + (".value()" if m.group(1) in HOLDER_SOUNDS else ""), text)
    text = re.sub(r"\.invulnerableTime\s*=\s*([^;]+);", r".setInvulnerableTime(\1);", text)
    text = re.sub(r"\bhasImpulse\b", "needsSync", text)
    text = text.replace(".setSecondsOnFire(", ".igniteForSeconds(")
    text = re.sub(r"\bBlockPathTypes\b", "PathType", text)
    for a, b in EFFECTS.items():
        text = re.sub(r"\bMobEffects\." + a + r"\b", "MobEffects." + b, text)
    for a, b in sorted(CAT_SOUNDS.items(), key=lambda kv: -len(kv[0])):
        text = re.sub(r"(?:net\.minecraft\.sounds\.)?\bSoundEvents\." + a + r"\b", f"com.kittytalents.util.CatSounds.{b}()", text)
    text = fix_display_message(text)
    text = re.sub(r"(?:net\.minecraftforge\.network\.)?\bNetworkHooks\.openScreen\(\s*([\w.()]+?),\s*", r"\1.openMenu(", text)
    text = re.sub(r"(?:net\.minecraftforge\.network\.)?\bNetworkHooks\.openScreen\(\s*\(ServerPlayer\)\s*(\w+),\s*", r"((ServerPlayer) \1).openMenu(", text)
    text = re.sub(r"import net\.minecraftforge\.network\.NetworkHooks;\n", "", text)
    text = text.replace(".getOwnerUUID()", ".getOwnerUUID()")
    return text

n = 0
for p in ROOT.rglob("*.java"):
    t = p.read_text(encoding="utf-8")
    u = process2(process(t))
    if u != t:
        p.write_text(u, encoding="utf-8"); n += 1
print("changed", n, "files")
