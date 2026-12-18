"""Summarise build/port.log: python triage.py [include-substring] [exclude-substring] [--files]"""
import re, sys
from collections import Counter
from pathlib import Path

log = (Path(__file__).resolve().parents[2] / "build/port.log").read_text(encoding="utf-8", errors="replace").splitlines()
args = [a for a in sys.argv[1:] if not a.startswith("--")]
inc = args[0] if len(args) > 0 else ""
exc = args[1] if len(args) > 1 else None
seen = set()
msgs, files = Counter(), Counter()
for i, line in enumerate(log):
    m = re.search(r"kittytalents[\\/](.+?\.java):(\d+): error: (.*)", line)
    if not m:
        continue
    f, ln, msg = m.group(1).replace("\\", "/"), m.group(2), m.group(3)
    if (f, ln, msg) in seen or inc not in f or (exc and exc in f):
        continue
    seen.add((f, ln, msg))
    if "cannot find symbol" in msg and i + 2 < len(log):
        sym = log[i + 2].strip()
        msg = sym.split("location")[0].strip()
    files[f] += 1
    msgs[msg] += 1
print("unique errors:", sum(files.values()))
for k, v in (files if "--files" in sys.argv else msgs).most_common(80):
    print(f"{v:5} {k}")
