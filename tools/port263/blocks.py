"""Blocks to 26.3: use -> useItemOn, onRemove -> BlockEntity#preRemoveSideEffects, DirectionProperty -> EnumProperty."""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "src/main/java/com/kittytalents"
BLOCK = ROOT / "block"


def body_span(s, start):
    i = s.index("{", start)
    depth, j, q = 0, i, None
    while True:
        c = s[j]
        if q:
            if c == "\\": j += 1
            elif c == q: q = None
        elif c in "\"'": q = c
        elif c == "{": depth += 1
        elif c == "}":
            depth -= 1
            if depth == 0:
                return i, j
        j += 1


for p in ROOT.rglob("*.java"):
    s = p.read_text(encoding="utf-8")
    t = s
    s = re.sub(r"\bDirectionProperty\b(?!;)", "EnumProperty<net.minecraft.core.Direction>", s)
    s = s.replace("import net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.core.Direction>;", "import net.minecraft.world.level.block.state.properties.EnumProperty;")
    s = s.replace(".getMaxBuildHeight()", ".getMaxY()")
    s = re.sub(r"\.dimension\(\)\.location\(\)", ".dimension().identifier()", s)
    if s != t:
        p.write_text(s, encoding="utf-8")

for p in sorted(BLOCK.glob("*Block.java")):
    s = p.read_text(encoding="utf-8")
    t = s
    s = re.sub(r"public InteractionResult use\(BlockState (\w+), Level (\w+), BlockPos (\w+), Player (\w+), InteractionHand (\w+), BlockHitResult (\w+)\)",
               r"protected InteractionResult useItemOn(ItemStack heldStack, BlockState \1, Level \2, BlockPos \3, Player \4, InteractionHand \5, BlockHitResult \6)", s)
    if "useItemOn(ItemStack heldStack" in s and "import net.minecraft.world.item.ItemStack;" not in s:
        s = s.replace("import net.minecraft.world.InteractionResult;", "import net.minecraft.world.InteractionResult;\nimport net.minecraft.world.item.ItemStack;")
    m = re.search(r"(@Override\s*)?public void onRemove\(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving\)\s*", s)
    if m:
        o, c = body_span(s, m.start())
        s = s[:m.start()].rstrip() + "\n" + s[c + 1:]
        be = p.name.replace("Block.java", "BlockEntity.java")
        bp = BLOCK / be
        b = bp.read_text(encoding="utf-8")
        if "preRemoveSideEffects" not in b:
            hook = ("\n    /** Drops the contents when the block is broken or replaced (1.20.1 did this in Block#onRemove). */\n"
                    "    @Override\n    public void preRemoveSideEffects(BlockPos pos, BlockState state) {\n"
                    "        super.preRemoveSideEffects(pos, state);\n        dropContents();\n    }\n")
            b = b.rstrip()
            assert b.endswith("}")
            b = b[:-1].rstrip() + "\n" + hook + "}\n"
            bp.write_text(b, encoding="utf-8")
    if s != t:
        p.write_text(s, encoding="utf-8")
        print("ported", p.name)
