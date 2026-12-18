"""List unique compile errors with the offending line: python list_errors.py [include] [exclude]"""
import re
import sys
from pathlib import Path

log = (Path(__file__).resolve().parents[2] / "build/port.log").read_text(encoding="utf-8", errors="replace").splitlines()
inc = sys.argv[1] if len(sys.argv) > 1 else ""
exc = sys.argv[2] if len(sys.argv) > 2 else None
seen = set()
for i, line in enumerate(log):
    m = re.search(r"kittytalents[\\/](.+?\.java):(\d+): error: (.*)", line)
    if not m:
        continue
    f = m.group(1).replace("\\", "/")
    if inc not in f or (exc and f.startswith(exc)):
        continue
    key = (f, m.group(2), m.group(3))
    if key in seen:
        continue
    seen.add(key)
    msg = m.group(3)
    code = log[i + 1].strip() if i + 1 < len(log) else ""
    if "cannot find symbol" in msg:
        for j in range(i + 1, min(i + 5, len(log))):
            if "symbol:" in log[j]:
                msg = "sym " + log[j].split("symbol:")[1].strip()
                break
    print(f"{f}:{m.group(2)} {msg[:95]} || {code[:120]}")
