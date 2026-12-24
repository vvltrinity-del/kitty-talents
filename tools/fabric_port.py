"""Mechanical part of the Fabric port: every NeoForge name becomes the stand-in of the same name in
com.kittytalents.loader (net.neoforged.X.Y -> com.kittytalents.loader.X.Y), so the game code stays the same as on main.

    python tools/fabric_port.py [file or folder ...]     (default: src/main/java)

Safe to run again, for example on files merged in from main. What it cannot do is listed in docs/notes (fabric port).
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java"


def port(s: str) -> str:
    s = s.replace("net.neoforged.", "com.kittytalents.loader.")
    # NeoForge adds these methods to vanilla classes; on Fabric they are static helpers.
    s = re.sub(r"\b([A-Za-z_]\w*(?:\(\))?)\.getPersistentData\(\)", r"com.kittytalents.loader.Attachments.persistentData(\1)", s)
    s = re.sub(r"(?<![.\w])getPersistentData\(\)", "com.kittytalents.loader.Attachments.persistentData(this)", s)
    s = re.sub(r"\b([A-Za-z_]\w*)\.isFakePlayer\(\)", r"(\1 instanceof com.kittytalents.loader.neoforge.common.util.FakePlayer)", s)
    return s


def main():
    targets = [Path(a) for a in sys.argv[1:]] or [JAVA]
    n = 0
    for t in targets:
        for f in ([t] if t.is_file() else sorted(t.rglob("*.java"))):
            if "/kittytalents/loader/" in f.as_posix():
                continue
            old = f.read_text(encoding="utf-8")
            new = port(old)
            if new != old:
                f.write_text(new, encoding="utf-8", newline="")
                n += 1
    print("changed", n)


if __name__ == "__main__":
    main()
