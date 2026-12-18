"""Boot the dev server (gradlew runServer), wait for "Done (", run commands, stop. Log: build/server_run.log

    python drive_server.py [timeout_seconds] ["command" ...]
"""
import os
import subprocess
import sys
import threading
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
LOG = ROOT / "build/server_run.log"
timeout = int(sys.argv[1]) if len(sys.argv) > 1 else 600
commands = sys.argv[2:]

env = dict(os.environ, JAVA_HOME="C:/Users/VivianV/.gradle/jdks/eclipse_adoptium-25-amd64-windows.2")
proc = subprocess.Popen([str(ROOT / "gradlew.bat"), "runServer", "--no-configuration-cache", "-q"], cwd=ROOT, env=env,
                        stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, encoding="utf-8", errors="replace")
lines = []
done = threading.Event()
failed = threading.Event()


def reader():
    with LOG.open("w", encoding="utf-8") as f:
        for line in proc.stdout:
            f.write(line)
            f.flush()
            lines.append(line)
            if "Done (" in line and "For help" in line:
                done.set()
            if "Failed to start the minecraft server" in line or "Failed to load registries" in line or "Mod Loading has failed" in line:
                failed.set()


threading.Thread(target=reader, daemon=True).start()
start = time.time()
while not done.is_set() and not failed.is_set() and proc.poll() is None and time.time() - start < timeout:
    time.sleep(1)
if done.is_set():
    print(f"server up after {time.time() - start:.0f}s")
    for c in commands:
        proc.stdin.write(c + "\n"); proc.stdin.flush()
        time.sleep(3)
    proc.stdin.write("stop\n"); proc.stdin.flush()
    try:
        proc.wait(120)
    except subprocess.TimeoutExpired:
        proc.kill()
else:
    print("server did NOT reach Done; exit code", proc.poll())
    time.sleep(3)
    if proc.poll() is None:
        subprocess.run(["taskkill", "/F", "/T", "/PID", str(proc.pid)], capture_output=True)
time.sleep(1)
print("errors/warnings mentioning kittytalents or exceptions:")
for l in lines:
    low = l.lower()
    if ("error" in low or "exception" in low or "failed" in low) and ("kitty" in low or "exception" in low):
        print(l.rstrip()[:300].encode("ascii", "replace").decode())
