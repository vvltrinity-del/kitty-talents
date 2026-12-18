"""Mechanical part of the Fabric port: Forge imports and calls -> com.kittytalents.platform. Run once; kept for reference."""
import glob
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src/main/java/com/kittytalents"
SKIP = ("/test/", "/client/debug/", "/compat/jei/", "/compat/jade/", "/platform/", "/mixin/")

IMPORTS = {
    "net.minecraftforge.registries.DeferredRegister": "com.kittytalents.platform.registry.DeferredRegister",
    "net.minecraftforge.registries.RegistryObject": "com.kittytalents.platform.registry.RegistryObject",
    "net.minecraftforge.items.IItemHandler": "com.kittytalents.platform.items.IItemHandler",
    "net.minecraftforge.items.IItemHandlerModifiable": "com.kittytalents.platform.items.IItemHandlerModifiable",
    "net.minecraftforge.items.ItemStackHandler": "com.kittytalents.platform.items.ItemStackHandler",
    "net.minecraftforge.items.SlotItemHandler": "com.kittytalents.platform.items.SlotItemHandler",
    "net.minecraftforge.items.ItemHandlerHelper": "com.kittytalents.platform.items.ItemHandlerHelper",
    "net.minecraftforge.items.wrapper.RangedWrapper": "com.kittytalents.platform.items.RangedWrapper",
    "net.minecraftforge.energy.IEnergyStorage": "com.kittytalents.platform.energy.IEnergyStorage",
    "net.minecraftforge.energy.EnergyStorage": "com.kittytalents.platform.energy.EnergyStorage",
    "net.minecraftforge.common.ForgeConfigSpec": "com.kittytalents.platform.config.ConfigSpec",
    "net.minecraftforge.event.entity.living.LivingHurtEvent": "com.kittytalents.platform.event.LivingHurtEvent",
    "net.minecraftforge.event.entity.living.LivingDamageEvent": "com.kittytalents.platform.event.LivingDamageEvent",
    "net.minecraftforge.event.entity.living.LivingAttackEvent": "com.kittytalents.platform.event.LivingAttackEvent",
    "net.minecraftforge.event.entity.living.LivingFallEvent": "com.kittytalents.platform.event.LivingFallEvent",
    "net.minecraftforge.event.entity.living.LivingKnockBackEvent": "com.kittytalents.platform.event.LivingKnockBackEvent",
    "net.minecraftforge.event.entity.living.LivingDeathEvent": "com.kittytalents.platform.event.LivingDeathEvent",
    "net.minecraftforge.event.entity.living.LivingDropsEvent": "com.kittytalents.platform.event.LivingDropsEvent",
    "net.minecraftforge.event.entity.living.LivingEvent": "com.kittytalents.platform.event.LivingEvent",
    "net.minecraftforge.event.entity.EntityJoinLevelEvent": "com.kittytalents.platform.event.EntityJoinLevelEvent",
    "net.minecraftforge.event.TickEvent": "com.kittytalents.platform.event.TickEvent",
}
DROP_IMPORTS = re.compile(r"^import net\.minecraftforge\.(eventbus\.api\.listener\.SubscribeEvent|eventbus\.api\.listener\.Priority|"
                          r"fml\.common\.Mod|api\.distmarker\.Dist|api\.distmarker\.OnlyIn|common\.util\.LazyOptional|"
                          r"common\.capabilities\.\w+|fml\.ModList|fml\.loading\.\w+|common\.MinecraftForge);\n", re.M)
REGISTRIES = {"BLOCKS": "BLOCK", "ITEMS": "ITEM", "ENTITY_TYPES": "ENTITY_TYPE", "BLOCK_ENTITY_TYPES": "BLOCK_ENTITY_TYPE",
              "MENU_TYPES": "MENU", "RECIPE_SERIALIZERS": "RECIPE_SERIALIZER", "RECIPE_TYPES": "RECIPE_TYPE",
              "SOUND_EVENTS": "SOUND_EVENT", "MOB_EFFECTS": "MOB_EFFECT", "ENCHANTMENTS": "ENCHANTMENT",
              "PARTICLE_TYPES": "PARTICLE_TYPE"}

changed = 0
for path in glob.glob(str(ROOT / "**/*.java"), recursive=True):
    norm = path.replace("\\", "/")
    if any(s in norm for s in SKIP):
        continue
    s = Path(path).read_text(encoding="utf-8")
    o = s
    for old, new in IMPORTS.items():
        s = s.replace(f"import {old};", f"import {new};")
        s = s.replace(old + ".", new + ".").replace(old + " ", new + " ").replace(old + "(", new + "(")
    s = DROP_IMPORTS.sub("", s)
    s = s.replace("import net.minecraftforge.registries.ForgeRegistries;", "import net.minecraft.core.registries.BuiltInRegistries;\nimport net.minecraft.core.registries.Registries;")
    for f, v in REGISTRIES.items():
        s = re.sub(rf"DeferredRegister\.create\((?:net\.minecraftforge\.registries\.)?ForgeRegistries\.{f}\b", f"DeferredRegister.create(net.minecraft.core.registries.Registries.{v}", s)
        s = re.sub(rf"(?:net\.minecraftforge\.registries\.)?ForgeRegistries\.{f}\b", f"net.minecraft.core.registries.BuiltInRegistries.{v}", s)
    # annotations
    s = re.sub(r"^\s*@SubscribeEvent(\([^)]*\))?\s*\n", "", s, flags=re.M)
    s = re.sub(r"^\s*@(?:net\.minecraftforge\.fml\.common\.)?Mod\.EventBusSubscriber(\([^)]*\))?\s*\n", "", s, flags=re.M)
    s = re.sub(r"^\s*@OnlyIn\([^)]*\)\s*\n", "", s, flags=re.M)
    # loader services
    s = re.sub(r"(?:net\.minecraftforge\.fml\.)?ModList\.(?:get\(\)\.)?isLoaded\(", "com.kittytalents.platform.Platform.isModLoaded(", s)
    s = re.sub(r"(?:net\.minecraftforge\.fml\.loading\.)?FMLPaths\.CONFIGDIR\.get\(\)", "com.kittytalents.platform.Platform.configDir()", s)
    s = re.sub(r"(?:net\.minecraftforge\.fml\.loading\.)?FMLPaths\.GAMEDIR\.get\(\)", "net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir()", s)
    s = re.sub(r"(?:net\.minecraftforge\.server\.)?ServerLifecycleHooks\.getCurrentServer\(\)", "com.kittytalents.platform.Platform.getCurrentServer()", s)
    s = re.sub(r"(?:net\.minecraftforge\.fml\.loading\.)?FMLEnvironment\.dist\s*==\s*(?:net\.minecraftforge\.api\.distmarker\.)?Dist\.CLIENT", "com.kittytalents.platform.Platform.isClient()", s)
    # persistent data
    s = re.sub(r"\b([A-Za-z_][\w]*(?:\(\))?)\.getPersistentData\(\)", r"com.kittytalents.platform.Attachments.persistentData(\1)", s)
    s = re.sub(r"(?<![.\w])getPersistentData\(\)", "com.kittytalents.platform.Attachments.persistentData(this)", s)
    # config
    s = s.replace("ConfigSpec.Builder", "ConfigSpec.Builder").replace("ForgeConfigSpec", "ConfigSpec")
    if s != o:
        Path(path).write_text(s, encoding="utf-8")
        changed += 1
print("changed", changed)
