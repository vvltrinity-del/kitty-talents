"""NBT getter rewrites for 26.x (CompoundTag getters return Optional now). Idempotent."""
import re
from pathlib import Path
ROOT = Path(__file__).resolve().parents[2] / "src/main/java"
ARG = r'("[^"]*"|[A-Za-z_][\w.]*(?:\.getKey\(\))?)'
DEF = {"getInt": "0", "getBoolean": "false", "getString": '""', "getFloat": "0f", "getDouble": "0d",
       "getLong": "0L", "getByte": "(byte) 0", "getShort": "(short) 0"}
def fix(t):
    for m, d in DEF.items():
        t = re.sub(r"\." + m + r"\(" + ARG + r"\)", lambda mo: mo.group(0) if ("ModGameRules" in mo.group(1) or mo.group(1) in ("ctx", "context")) else f".{m}Or({mo.group(1)}, {d})", t)
    t = re.sub(r"\.getCompound\(" + ARG + r"\)", r".getCompoundOrEmpty(\1)", t)
    t = re.sub(r"\.getList\(" + ARG + r",\s*(?:Tag\.TAG_\w+|\d+|net\.minecraft\.nbt\.Tag\.TAG_\w+)\)", r".getListOrEmpty(\1)", t)
    t = re.sub(r"\.contains\(" + ARG + r",\s*(?:Tag\.TAG_\w+|\d+|net\.minecraft\.nbt\.Tag\.TAG_\w+)\)", r".contains(\1)", t)
    REC = r"([A-Za-z_][\w]*(?:\.[A-Za-z_]\w*(?:\(\))?)*)"
    t = re.sub(REC + r"\.hasUUID\(" + ARG + r"\)", r"com.kittytalents.util.NbtCompat.hasUUID(\1, \2)", t)
    t = re.sub(REC + r"\.getUUID\(" + ARG + r"\)", r"com.kittytalents.util.NbtCompat.getUUID(\1, \2)", t)
    t = re.sub(REC + r"\.putUUID\(" + ARG + r",\s*", r"com.kittytalents.util.NbtCompat.putUUID(\1, \2, ", t)
    t = re.sub(r"(?:net\.minecraft\.nbt\.)?NbtUtils\.writeBlockPos\(", "com.kittytalents.util.NbtCompat.writeBlockPos(", t)
    t = re.sub(r"(?:net\.minecraft\.nbt\.)?NbtUtils\.readBlockPos\(", "com.kittytalents.util.NbtCompat.readBlockPos(", t)
    return t
n = 0
for p in ROOT.rglob("*.java"):
    if p.name == "NbtCompat.java": continue
    s = p.read_text(encoding="utf-8"); u = fix(s)
    if u != s: p.write_text(u, encoding="utf-8"); n += 1
print("changed", n)
