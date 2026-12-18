"""Block entity save/load/sync to 26.3 (ValueOutput/ValueInput, registry-aware item handlers). One-off."""
import re
from pathlib import Path

BLOCK = Path(__file__).resolve().parents[2] / "src/main/java/com/kittytalents/block"


def body_span(s, start):
    """start: index of a method header; returns (open_brace_index, close_brace_index)."""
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


def port(s):
    # saveAdditional(CompoundTag) -> writeKitty(CompoundTag) + bridge
    m = re.search(r"(@Override\s*)?protected void saveAdditional\(CompoundTag tag\)\s*", s)
    if m:
        o, c = body_span(s, m.start())
        body = s[o + 1:c].replace("        super.saveAdditional(tag);\n", "", 1)
        new = ("@Override\n    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {\n"
               "        super.saveAdditional(output);\n"
               "        CompoundTag tag = new CompoundTag();\n"
               "        writeKitty(tag);\n"
               "        com.kittytalents.util.NbtCompat.write(output, tag);\n"
               "    }\n\n"
               "    /** The block's own data, with the same keys as 1.20.1. */\n"
               "    protected void writeKitty(CompoundTag tag) {" + body + "}")
        s = s[:m.start()] + new + s[c + 1:]
    m = re.search(r"(@Override\s*)?public void load\(CompoundTag tag\)\s*", s)
    if m:
        o, c = body_span(s, m.start())
        body = s[o + 1:c].replace("        super.load(tag);\n", "", 1)
        new = ("@Override\n    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {\n"
               "        super.loadAdditional(input);\n"
               "        readKitty(com.kittytalents.util.NbtCompat.read(input));\n"
               "    }\n\n"
               "    protected void readKitty(CompoundTag tag) {" + body + "}")
        s = s[:m.start()] + new + s[c + 1:]
    m = re.search(r"(@Override\s*)?public CompoundTag getUpdateTag\(\)\s*", s)
    if m:
        o, c = body_span(s, m.start())
        body = s[o + 1:c]
        body = body.replace("CompoundTag tag = super.getUpdateTag();", "CompoundTag tag = new CompoundTag();")
        body = body.replace("saveAdditional(tag);", "writeKitty(tag);")
        new = ("@Override\n    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {" + body + "}")
        s = s[:m.start()] + new + s[c + 1:]
    # item/energy handlers need registries now
    s = re.sub(r"\b(\w+)\.serializeNBT\(\)", r"\1.serializeNBT(com.kittytalents.util.NbtCompat.registries(level))", s)
    s = re.sub(r"\b(inventory|\w*[Ii]nventory\w*|\w*[Hh]andler\w*|energyStorage)\.deserializeNBT\(",
               r"\1.deserializeNBT(com.kittytalents.util.NbtCompat.registries(level), ", s)
    return s


for p in sorted(BLOCK.glob("*BlockEntity.java")):
    t = p.read_text(encoding="utf-8")
    u = port(t)
    if u != t:
        p.write_text(u, encoding="utf-8")
        print("ported", p.name)
