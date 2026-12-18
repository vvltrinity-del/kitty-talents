"""Networking call-site rewrites for Forge 66 (send(msg, target), with(entity), item stacks via registry codecs)."""
import re, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parent))
from rename import split_args
ROOT = Path(__file__).resolve().parents[2] / "src/main/java"

def fix(s):
    out, pos = [], 0
    for m in re.finditer(r"PacketHandler\.INSTANCE\.send\(", s):
        if m.start() < pos: continue
        args, end = split_args(s, m.end() - 1)
        out.append(s[pos:m.start()])
        if len(args) == 2 and "PacketDistributor" in args[0]:
            tgt = re.sub(r"\.with\(\s*\(\)\s*->\s*", ".with(", args[0].strip())
            out.append(f"PacketHandler.INSTANCE.send({args[1].strip()}, {tgt})")
        else:
            out.append(s[m.start():end])
        pos = end
    out.append(s[pos:])
    s = "".join(out)
    s = re.sub(r"\b(\w+)\.writeItem\(", r"com.kittytalents.network.PacketBase.writeItem(\1, ", s)
    s = re.sub(r"\b(\w+)\.readItem\(\)", r"com.kittytalents.network.PacketBase.readItem(\1)", s)
    return s

for p in ROOT.rglob("*.java"):
    t = p.read_text(encoding="utf-8"); u = fix(t)
    if u != t: p.write_text(u, encoding="utf-8"); print(p.name)
