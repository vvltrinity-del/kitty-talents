"""Second, still mechanical pass (blocks, capabilities, ticks, packets). Usage: batch2.py <java source root>"""
import re, sys
from pathlib import Path
R = Path(sys.argv[1]) / "com/kittytalents"

def caps(s, stem):
    """LazyOptional fields -> plain fields; getCapability -> itemHandler(side) / energy()."""
    out, i = "", 0
    for m in re.finditer(r"LazyOptional<(\w+)> (\w+) = LazyOptional\.of\(\(\) -> ", s):
        d, j = 1, m.end()
        while d:
            d += s[j] == "("; d -= s[j] == ")"; j += 1
        out += s[i:m.start()] + f"{m[1]} {m[2]} = " + s[m.end():j - 1]; i = j
    s = out + s[i:]
    m = re.search(r"    @Override\n    public <T> @NotNull LazyOptional<T> getCapability\(.*?\n    }\n", s, re.S)
    if m:
        b = m[0]
        items = b[b.index("ForgeCapabilities.ITEM_HANDLER) {") + len("ForgeCapabilities.ITEM_HANDLER) {"):b.index("        return super.getCapability")]
        items = items.rstrip()[:-1].rstrip()
        items = re.sub(r"^    ", "", items, flags=re.M).replace(".cast()", "")
        new = f"    /** What pipes and hoppers see from {{@code side}} (null: everything). */\n    public IItemHandler itemHandler(@Nullable Direction side) {{{items}\n    }}\n"
        e = re.search(r"ForgeCapabilities\.ENERGY\) \{\s*return (\w+)\.cast", b)
        if e: new += f"\n    public IEnergyStorage energy() {{\n        return {e[1]};\n    }}\n"
        s = s.replace(b, new)
    s = re.sub(r"\n    @Override\n    public void invalidateCaps\(\) \{.*?\n    }\n", "", s, flags=re.S)
    return s

TICK = [
    (r"(?:net\.neoforged\.neoforge\.event\.)?TickEvent\.ClientTickEvent event", "net.neoforged.neoforge.client.event.ClientTickEvent.Post event"),
    (r"(?:net\.neoforged\.neoforge\.event\.)?TickEvent\.RenderTickEvent event", "net.neoforged.neoforge.client.event.RenderFrameEvent.Post event"),
    (r"(?:net\.neoforged\.neoforge\.event\.)?TickEvent\.ServerTickEvent event", "net.neoforged.neoforge.event.tick.ServerTickEvent.Post event"),
    (r"(?:net\.neoforged\.neoforge\.event\.)?TickEvent\.LevelTickEvent event", "net.neoforged.neoforge.event.tick.LevelTickEvent.Post event"),
    (r"(?:net\.neoforged\.neoforge\.event\.)?TickEvent\.PlayerTickEvent event", "net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event"),
    (r"LivingEvent\.LivingTickEvent event", "net.neoforged.neoforge.event.tick.EntityTickEvent.Pre event"),
    (r"\n +if \(event\.phase != (?:[\w.]*)TickEvent\.Phase\.END\) return;", ""),
    (r"event\.phase != (?:[\w.]*)TickEvent\.Phase\.END \|\| ", ""),
    (r" \|\| event\.phase != (?:[\w.]*)TickEvent\.Phase\.END", ""),
]

for p in R.rglob("*.java"):
    b = p.read_bytes(); crlf = b"\r\n" in b
    t = s = b.decode("utf-8").replace("\r\n", "\n"); stem = p.stem
    for a, c in TICK: s = re.sub(a, c, s)
    if "BlockEntity" in stem:
        s = caps(s, stem).replace("saveAdditional(tag);", "saveAdditional(tag, registries);")
    s = re.sub(r"import net\.neoforged\.neoforge\.(common\.capabilities\.\w+|common\.util\.LazyOptional|event\.TickEvent|network\.NetworkHooks|network\.PacketDistributor|client\.gui\.overlay\.\w+|common\.IPlantable|client\.event\.RenderGuiOverlayEvent);\n", lambda m: m[0] if "PacketDistributor" in m[0] and stem == "PacketHandler" else "", s)
    # blocks
    if re.search(r"class \w+ extends (BaseEntityBlock|\w*Block)\b", s) and "/block/" in p.as_posix():
        if re.search(r"class \w+ extends BaseEntityBlock", s):
            s = re.sub(r"(public class (\w+) extends BaseEntityBlock[^{]*\{\n)", r"\1    public static final com.mojang.serialization.MapCodec<\2> CODEC = simpleCodec(\2::new);\n\n    @Override\n    protected com.mojang.serialization.MapCodec<\2> codec() {\n        return CODEC;\n    }\n\n", s, 1)
        s = re.sub(r"    @Override\n(?:    @SuppressWarnings\([^)]*\)\n)?    public InteractionResult use\(BlockState (\w+), Level (\w+), BlockPos (\w+), Player (\w+), InteractionHand (\w+), BlockHitResult (\w+)\) \{",
                   r"    @Override\n    protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack held, BlockState \1, Level \2, BlockPos \3, Player \4, InteractionHand \5, BlockHitResult \6) {\n        return com.kittytalents.util.BlockUse.of(use(\1, \2, \3, \4, \5, \6));\n    }\n\n    /** Any right-click, empty hand included. */\n    public InteractionResult use(BlockState \1, Level \2, BlockPos \3, Player \4, InteractionHand \5, BlockHitResult \6) {", s)
    s = re.sub(r"(?:net\.neoforged\.neoforge\.network\.)?NetworkHooks\.openScreen\((\w+), ", r"\1.openMenu(", s)
    s = re.sub(r"PacketHandler\.INSTANCE\.send\(\s*PacketDistributor\.TRACKING_ENTITY_AND_SELF\.with\(\(\) -> (\w+)\),\s*", r"PacketHandler.sendToTracking(\1, ", s)
    s = s.replace("isSameItemSameTags(", "isSameItemSameComponents(").replace(".setSecondsOnFire(", ".igniteForSeconds(")
    s = re.sub(r"\.setTame\((true|false)\)", r".setTame(\1, true)", s)
    s = re.sub(r"(?:net\.minecraft\.nbt\.)?NbtUtils\.readBlockPos\(", "com.kittytalents.util.NbtPos.read(", s)
    s = re.sub(r"(?:net\.minecraft\.nbt\.)?NbtUtils\.writeBlockPos\(", "com.kittytalents.util.NbtPos.write(", s)
    s = re.sub(r"\.getMobType\(\) (==|!=) (?:net\.minecraft\.world\.entity\.)?MobType\.UNDEAD", lambda m: ".getType().is(net.minecraft.tags.EntityTypeTags.UNDEAD)" + (" == false" if m[1] == "!=" else ""), s)
    s = re.sub(r"(\w+) -> (\w+)(\.getType\(\)\.is\([\w.]+\)) == false", r"\1 -> !\2\3", s)
    s = re.sub(r"import net\.minecraft\.world\.entity\.MobType;\n", "", s)
    s = s.replace("pathfinder.BlockPathTypes", "pathfinder.PathType").replace("BlockPathTypes", "PathType")
    s = re.sub(r"(\w+)\.setMaxUpStep\(([\d.F]+)\)", r"\1.setStepHeight(\2)", s)
    s = re.sub(r"\.setStepHeight\(([\d.]+)F\)", r".setStepHeight(\1D)", s)
    s = re.sub(r"\.isIndirect\(\)", ".isDirect() == false", s)
    s = re.sub(r"playSound\((SoundEvents\.(?:ARMOR_EQUIP_\w+|SOUL_ESCAPE)),", r"playSound(\1.value(),", s)
    s = s.replace("CommonHooks.getBurnTime(stackInSlot, null)", "stackInSlot.getBurnTime(null)").replace("CommonHooks.getBurnTime(fuel, null)", "fuel.getBurnTime(null)")
    s = re.sub(r"!NeoForge\.EVENT_BUS\.post\((\w+)\);", r"!NeoForge.EVENT_BUS.post(\1).isCanceled();", s)
    s = re.sub(r"if \(NeoForge\.EVENT_BUS\.post\((\w+)\)\)", r"if (NeoForge.EVENT_BUS.post(\1).isCanceled())", s)
    s = s.replace("Blocks.GRASS)", "Blocks.SHORT_GRASS)").replace(".getAverageTickTime()", ".getAverageTickTimeNanos() / 1.0E6F")
    # gui
    s = re.sub(r"mouseScrolled\(double (\w+), double (\w+), double (\w+)\)", r"mouseScrolled(double \1, double \2, double scrollX, double \3)", s)
    s = re.sub(r"super\.mouseScrolled\((\w+), (\w+), (\w+)\)", r"super.mouseScrolled(\1, \2, scrollX, \3)", s)
    s = s.replace("getFrameTime()", "getTimer().getGameTimeDeltaPartialTick(true)")
    s = s.replace("RenderGuiOverlayEvent.Post", "net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Post")
    s = re.sub(r"event\.getOverlay\(\)\.id\(\)\.equals\(VanillaGuiOverlay\.(\w+)\.id\(\)\)", r"event.getName().equals(net.neoforged.neoforge.client.gui.VanillaGuiLayers.\1)", s)
    if "RenderGuiLayerEvent" in s:
        s = s.replace("event.getPartialTick()", "event.getPartialTick().getGameTimeDeltaPartialTick(false)").replace("event.getWindow()", "Minecraft.getInstance().getWindow()")
    s = re.sub(r"BufferBuilder buf = tess\.getBuilder\(\);\s*buf\.begin\(", "BufferBuilder buf = tess.begin(", s)
    s = s.replace("tess.end();", "com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(buf.buildOrThrow());")
    s = re.sub(r"Tesselator\.getInstance\(\)\.getBuilder\(\);\s*b\.begin\(", "Tesselator.getInstance().begin(", s).replace("drawWithShader(b.end())", "drawWithShader(b.buildOrThrow())")
    s = re.sub(r", 1\.0F, 1\.0F, 1\.0F, 1\.0F\);", ", -1);", s) if ".render(pose" in s or "renderToBuffer" in s else s
    if s != t: p.write_bytes((s.replace("\n", "\r\n") if crlf else s).encode("utf-8"))
