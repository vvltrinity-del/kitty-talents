"""Mechanical Forge 1.20.1 -> NeoForge 1.21.1 renames for Kitty Talents. Usage: rename.py <java source root>"""
import re, sys
from pathlib import Path
ROOT = Path(sys.argv[1])
N = "net.neoforged.neoforge."
FIRST = [  # exact names, before the package-wide rules
    ("net.minecraftforge.fml.common.Mod.EventBusSubscriber", "net.neoforged.fml.common.EventBusSubscriber"),
    ("net.minecraftforge.eventbus.api.", "net.neoforged.bus.api."),
    ("net.minecraftforge.api.distmarker.", "net.neoforged.api.distmarker."),
    ("net.minecraftforge.fml.DistExecutor", "com.kittytalents.util.DistExecutor"),
    ("net.minecraftforge.fml.", "net.neoforged.fml."),
    ("net.minecraftforge.common.MinecraftForge", N + "common.NeoForge"),
    ("net.minecraftforge.registries.ForgeRegistries", "net.minecraft.core.registries.BuiltInRegistries"),
    ("net.minecraftforge.registries.RegistryObject", N + "registries.DeferredHolder"),
    ("net.minecraftforge.common.ForgeConfigSpec", N + "common.ModConfigSpec"),
    ("net.minecraftforge.common.ForgeHooks", N + "common.CommonHooks"),
    ("net.minecraftforge.client.ForgeHooksClient", N + "client.ClientHooks"),
    ("net.minecraftforge.common.ForgeSpawnEggItem", N + "common.DeferredSpawnEggItem"),
    ("net.minecraftforge.common.extensions.IForgeMenuType", N + "common.extensions.IMenuTypeExtension"),
    ("net.minecraftforge.gametest.ForgeGameTestHooks", N + "gametest.GameTestHooks"),
    ("net.minecraftforge.common.util.INBTSerializable", N + "common.util.INBTSerializable"),
    ("net.minecraftforge.event.entity.SpawnPlacementRegisterEvent", N + "event.entity.RegisterSpawnPlacementsEvent"),
    ("net.minecraftforge.event.entity.living.LivingHurtEvent", N + "event.entity.living.LivingIncomingDamageEvent"),
    ("net.minecraftforge.event.entity.living.LivingAttackEvent", N + "event.entity.living.LivingIncomingDamageEvent"),
    ("net.minecraftforge.", N),
]
WORDS = {"MinecraftForge": "NeoForge", "ForgeConfigSpec": "ModConfigSpec", "ForgeHooks": "CommonHooks",
         "ForgeHooksClient": "ClientHooks", "ForgeSpawnEggItem": "DeferredSpawnEggItem", "IForgeMenuType": "IMenuTypeExtension",
         "ForgeRegistries": "BuiltInRegistries", "LivingHurtEvent": "LivingIncomingDamageEvent",
         "LivingAttackEvent": "LivingIncomingDamageEvent", "SpawnPlacementRegisterEvent": "RegisterSpawnPlacementsEvent"}
REG = {"BLOCK_ENTITY_TYPES": "BLOCK_ENTITY_TYPE", "ENTITY_TYPES": "ENTITY_TYPE", "ITEMS": "ITEM", "BLOCKS": "BLOCK", "MENU_TYPES": "MENU",
       "RECIPE_SERIALIZERS": "RECIPE_SERIALIZER", "RECIPE_TYPES": "RECIPE_TYPE", "SOUND_EVENTS": "SOUND_EVENT",
       "MOB_EFFECTS": "MOB_EFFECT", "ATTRIBUTES": "ATTRIBUTE", "ENCHANTMENTS": "ENCHANTMENT", "PARTICLE_TYPES": "PARTICLE_TYPE"}
HOLDER = {"ModItems": "Item", "ModBlocks": "net.minecraft.world.level.block.Block", "ModEntities": "EntityType<?>",
          "ModBlockEntities": "BlockEntityType<?>", "ModMenus": "MenuType<?>", "ModSounds": "SoundEvent",
          "ModCreativeTabs": "CreativeModeTab"}
RECV = r"([A-Za-z_]\w*(?:\.get\w*\(\))?)"
NB = "com.kittytalents.util.ItemNbt."


def args_end(s, i):
    d = 0
    for j in range(i, len(s)):
        d += s[j] in "([{"
        d -= s[j] in ")]}"
        if d == 0: return j


def top_commas(a):
    d = n = 0
    q = False
    for k, c in enumerate(a):
        if c == '"' and a[k-1:k] != "\\": q = not q
        if q: continue
        d += c in "([{"; d -= c in ")]}"
        n += c == "," and d == 0
    return n


def res_loc(s):
    out, i = "", 0
    for m in re.finditer(r"new (net\.minecraft\.resources\.)?ResourceLocation\(", s):
        e = args_end(s, m.end() - 1)
        two = top_commas(s[m.end():e]) == 1
        out += s[i:m.start()] + (m.group(1) or "") + "ResourceLocation." + ("fromNamespaceAndPath(" if two else "parse(")
        i = m.end()
    return out + s[i:]


def fix(s, stem):
    s = re.sub(r"@(?:net\.minecraftforge\.fml\.common\.)?Mod\.EventBusSubscriber", "@net.neoforged.fml.common.EventBusSubscriber", s)
    s = re.sub(r"(?<![\w.])(?:net\.minecraftforge\.fml\.common\.)?Mod\.EventBusSubscriber\.Bus\.FORGE", "net.neoforged.fml.common.EventBusSubscriber.Bus.GAME", s)
    s = re.sub(r"(?<![\w.])(?:net\.minecraftforge\.fml\.common\.)?Mod\.EventBusSubscriber\.Bus\.MOD", "net.neoforged.fml.common.EventBusSubscriber.Bus.MOD", s)
    for a, b in FIRST: s = s.replace(a, b)
    for a, b in WORDS.items(): s = re.sub(rf"(?<![\w]){a}(?!\w)", b, s)
    s = re.sub(r"BuiltInRegistries\.(\w+)", lambda m: "BuiltInRegistries." + REG.get(m[1], m[1]), s)
    s = re.sub(r"(BuiltInRegistries\.\w+)\.getValue\(", r"\1.get(", s)
    if stem in HOLDER: s = re.sub(r"\bRegistryObject<", f"DeferredHolder<{HOLDER[stem]}, ", s)
    s = re.sub(r"\bRegistryObject<", "java.util.function.Supplier<", s) if stem not in HOLDER and "Recipes" not in stem else s
    if stem == "ModRecipes":
        s = re.sub(r"\bRegistryObject<RecipeType", "DeferredHolder<RecipeType<?>, RecipeType", s)
        s = re.sub(r"\bRegistryObject<RecipeSerializer", "DeferredHolder<RecipeSerializer<?>, RecipeSerializer", s)
    s = res_loc(s)
    # item NBT
    s = re.sub(RECV + r"\.(?:getOrCreateTag|getTag)\(\)\.((?:put\w*|remove)\([^;]*\));", rf"{NB}edit(\1, t -> t.\2);", s)
    s = re.sub(RECV + r"\.hasTag\(\)", rf"{NB}has(\1)", s)
    s = re.sub(RECV + r"\.getTag\(\)", rf"{NB}get(\1)", s)
    # packets
    s = re.sub(r"PacketHandler\.INSTANCE\.send\((?:net\.neoforged\.neoforge\.network\.)?PacketDistributor\.PLAYER\.with\(\(\) -> ([^)]+?)\),\s*", r"PacketHandler.sendTo(\1, ", s)
    s = re.sub(r"PacketHandler\.INSTANCE\.send\((?:net\.neoforged\.neoforge\.network\.)?PacketDistributor\.TRACKING_ENTITY\.with\(\(\) -> ([^)]+?)\),\s*", r"PacketHandler.sendToTracking(\1, ", s)
    s = re.sub(r"PacketHandler\.INSTANCE\.send\((?:net\.neoforged\.neoforge\.network\.)?PacketDistributor\.ALL\.noArg\(\),\s*", r"PacketHandler.sendToAll(", s)
    s = s.replace("PacketHandler.INSTANCE.sendToServer(", "PacketHandler.sendToServer(")
    # block entities and saved data
    s = re.sub(r"void saveAdditional\((@\w+ )?CompoundTag (\w+)\)", r"void saveAdditional(CompoundTag \2, net.minecraft.core.HolderLookup.Provider registries)", s)
    s = re.sub(r"super\.saveAdditional\((\w+)\)", r"super.saveAdditional(\1, registries)", s)
    if "BlockEntity" in stem:
        s = re.sub(r"public void load\((@\w+ )?CompoundTag (\w+)\)", r"protected void loadAdditional(CompoundTag \2, net.minecraft.core.HolderLookup.Provider registries)", s)
        s = re.sub(r"super\.load\((\w+)\)", r"super.loadAdditional(\1, registries)", s)
        s = re.sub(r"CompoundTag getUpdateTag\(\)", "CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries)", s)
        s = s.replace("super.getUpdateTag()", "super.getUpdateTag(registries)").replace("saveWithoutMetadata()", "saveWithoutMetadata(registries)")
        s = re.sub(r"\.serializeNBT\(\)", ".serializeNBT(registries)", s)
        s = re.sub(r"\.deserializeNBT\((?!registries)", ".deserializeNBT(registries, ", s)
    if "extends SavedData" in s:
        s = re.sub(r"CompoundTag save\((@\w+ )?CompoundTag (\w+)\)", r"CompoundTag save(CompoundTag \2, net.minecraft.core.HolderLookup.Provider registries)", s)
    # items
    s = re.sub(r"appendHoverText\((@?\w* ?)ItemStack (\w+), (?:@\w+ )?(?:net\.minecraft\.world\.level\.)?Level (\w+),", r"appendHoverText(ItemStack \2, net.minecraft.world.item.Item.TooltipContext \3,", s)
    s = s.replace("saturationMod(", "saturationModifier(").replace(".alwaysEat()", ".alwaysEdible()").replace(".meat()", "")
    # vertices
    if "VertexConsumer" in s or "BufferBuilder" in s:
        for a, b in {"vertex": "addVertex", "uv": "setUv", "uv2": "setLight", "overlayCoords": "setOverlay", "normal": "setNormal", "color": "setColor"}.items():
            s = re.sub(rf"\.{a}\(", f".{b}(", s)
        s = s.replace(".endVertex()", "")
    s = s.replace("getPartialTick()", "getPartialTick()")
    return s


n = 0
for p in ROOT.rglob("*.java"):
    b = p.read_bytes(); crlf = b"\r\n" in b
    t = b.decode("utf-8").replace("\r\n", "\n"); u = fix(t, p.stem)
    if u != t:
        p.write_bytes((u.replace("\n", "\r\n") if crlf else u).encode("utf-8")); n += 1
print(n, "files changed")
