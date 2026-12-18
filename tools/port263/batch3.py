"""Third batch of API rewrites (common code)."""
import re
from pathlib import Path
from api import replace_calls

ROOT = Path(__file__).resolve().parents[2] / "src/main/java/com/kittytalents"
UNDEAD = "getType().is(net.minecraft.tags.EntityTypeTags.UNDEAD)"


def fix(s, name):
    # DistExecutor: client-bound packet handlers and client-only item branches call the client class directly.
    s = re.sub(r"(?:net\.minecraftforge\.fml\.)?DistExecutor\.unsafeRunWhenOn\(\s*(?:net\.minecraftforge\.api\.distmarker\.)?Dist\.CLIENT,\s*\(\)\s*->\s*\(\)\s*->\s*",
               "com.kittytalents.util.Sided.client(() -> ", s)
    s = s.replace("import net.minecraftforge.fml.DistExecutor;\n", "")
    # MobType is gone: undead is an entity type tag
    s = re.sub(r"(\w+(?:\(\))?)\.getMobType\(\)\s*!=\s*(?:net\.minecraft\.world\.entity\.)?MobType\.UNDEAD", r"!\1." + UNDEAD, s)
    s = re.sub(r"(\w+(?:\(\))?)\.getMobType\(\)\s*==\s*(?:net\.minecraft\.world\.entity\.)?MobType\.UNDEAD", r"\1." + UNDEAD, s)
    s = s.replace("import net.minecraft.world.entity.MobType;\n", "")
    # ModList
    s = s.replace("ModList.get() != null && ModList.get().isLoaded(", "ModList.isLoaded(")
    s = s.replace("ModList.get().isLoaded(", "ModList.isLoaded(")
    # NBT leftovers
    s = s.replace(".getAllKeys()", ".keySet()")
    s = re.sub(r"\.contains\(([^,()]+),\s*(?:CompoundTag|Tag|net\.minecraft\.nbt\.Tag)\.TAG_\w+\)", r".contains(\1)", s)
    s = re.sub(r"tag\.getIntArray\(\"(\w+)\"\)", r'tag.getIntArray("\1").orElse(new int[0])', s)
    s = re.sub(r"(\b\w+)\.getAsString\(\)", r'\1.asString().orElse("")', s)
    s = re.sub(r"\.getCompound\(([^()]*\+[^()]*)\)", r".getCompoundOrEmpty(\1)", s)
    # particles
    s = re.sub(r"\bParticleTypes\.(FLASH|ENTITY_EFFECT)\b(?=\s*,)", r"net.minecraft.core.particles.ColorParticleOption.create(ParticleTypes.\1, -1)", s)
    s = re.sub(r"\bParticleTypes\.DRAGON_BREATH\b(?=\s*,)", r"net.minecraft.core.particles.PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F)", s)
    s = re.sub(r"new DustParticleOptions\(new Vector3f\(([\d.]+)F, ([\d.]+)F, ([\d.]+)F\), ",
               r"new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, \1F, \2F, \3F), ", s)
    s = re.sub(r"new ItemParticleOption\(ParticleTypes\.ITEM, (\w+)\)", r"new ItemParticleOption(ParticleTypes.ITEM, \1.getItem())", s)
    # neutral mobs need the level
    s = re.sub(r"\.isAngryAt\((\w+)\)", r".isAngryAt(\1, (net.minecraft.server.level.ServerLevel) cat.level())", s)
    s = s.replace(".isIndirect()", ".isDirect() == false")
    # permissions
    s = re.sub(r"\.hasPermission\(2\)", ".permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)", s)
    # misc entity
    s = s.replace(".hurtMarked = true;", ".needsSync = true;")
    s = s.replace(".getMinBuildHeight()", ".getMinY()")
    s = s.replace(".isInWaterRainOrBubble()", ".isInWaterOrRain()")
    s = re.sub(r"(\w+)\.setInvulnerable\(", r"\1.setPermanentlyInvulnerable(", s)
    s = re.sub(r"\b(\w+)\.server\.getPlayerList\(\)", r"\1.level().getServer().getPlayerList()", s)
    s = re.sub(r"BaseAreas\.get\((\w+)\.server\)", r"BaseAreas.get(\1.level().getServer())", s)
    s = s.replace(".value().get()", ".value()")
    s = re.sub(r"\.drop\(([^;]+?), false\);", r".drop(\1, false, false);", s)
    s = re.sub(r"getCooldowns\(\)\.addCooldown\(this, ", "getCooldowns().addCooldown(player.getItemInHand(hand), ", s)
    s = re.sub(r"getCooldowns\(\)\.isOnCooldown\(this\)", "getCooldowns().isOnCooldown(player.getItemInHand(hand))", s)
    s = s.replace("net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND", "net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND")
    s = s.replace(".getHolderOrThrow(", ".getOrThrow(").replace(".registryOrThrow(", ".lookupOrThrow(")
    s = re.sub(r"\bBlockTags\.(COAL|LAPIS|REDSTONE|DIAMOND|EMERALD)_ORES\b", r"net.minecraft.tags.BlockItemTags.\1_ORES.block()", s)
    s = re.sub(r"\bItems\.RED_BED\b", "Items.RED_BED", s)
    s = s.replace("ForgeHooks.getBurnTime(", "com.kittytalents.util.Sided.burnTime(")
    s = s.replace("getEffect().getCategory()", "getEffect().value().getCategory()")
    return s


for p in ROOT.rglob("*.java"):
    t = p.read_text(encoding="utf-8")
    u = fix(t, p.name)
    if u != t:
        p.write_text(u, encoding="utf-8")
print("batch3 done")
