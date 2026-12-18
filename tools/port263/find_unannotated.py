"""Static methods taking an *Event parameter in @Mod.EventBusSubscriber classes without @SubscribeEvent (Forge 66 rejects them)."""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "src/main/java"
for p in ROOT.rglob("*.java"):
    rel = p.relative_to(ROOT).as_posix()
    if "client/debug" in rel or "/test/" in rel:
        continue
    s = p.read_text(encoding="utf-8")
    if "EventBusSubscriber" not in s:
        continue
    lines = s.splitlines()
    for i, line in enumerate(lines):
        m = re.search(r"static\s+[\w<>]+\s+(\w+)\(([\w.<>]*Event[\w.<>]*)\s+\w+\)", line)
        if m and "@SubscribeEvent" not in "\n".join(lines[max(0, i - 3):i]):
            print(f"{rel}:{i + 1}: {line.strip()[:150]}")
