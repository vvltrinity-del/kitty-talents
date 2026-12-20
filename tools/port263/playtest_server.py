"""Server playtest for the 26.3 port: two boots of the dev server against the same world.

Boot 1 builds an arena, summons owned Talented Cats of every role with abilities and ultimates, sets hostile mobs on
them, runs the game fast for a while, runs the audit, and saves. Boot 2 reloads the world and checks the cats came back.
Any exception or kittytalents error in either log fails the run.

    python tools/port263/playtest_server.py [gradle task, default runServer]
Logs: build/playtest_boot1.log, build/playtest_boot2.log
"""
import os
import re
import subprocess
import sys
import threading
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
TASK = sys.argv[1] if len(sys.argv) > 1 else "runServer"
JAVA_HOME = os.environ.get("KT_JAVA_HOME", "C:/Users/VivianV/.gradle/jdks/eclipse_adoptium-25-amd64-windows.2")
GRADLE = str(ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew"))
OWNER = "[I;1,2,3,4]"  # an offline player's UUID: the cats are owned, so owner-only code paths run

ROLES = ["DPS", "ASSASSIN", "TANK", "BRUISER", "SUPPORT", "HEALER", "CONTROLLER", "BREAKER", "SCOUT", "MOBILITY",
         "HYBRID", "MAGE", "NONE"]
SKILLS = ["feline_hiss", "feline_dash", "fortress_guard", "healing_purr", "shadow_strike", "volt_dash", "inferno_spin",
          "frost_nova", "tidal_surge", "venom_fang", "ice_lance", "toxic_cloud", "arcane_blink"]
ULTS = ["catnip_frenzy", "soul_flame_barrage", "apex_predator", "celestial_purr", "tempest_claws", "blizzard",
        "plague_bloom", "starfall"]
MODES = ["GUARD", "AGGRESSIVE", "HUNTING", "STAY", "WANDER", "FOLLOW", "TACTICAL", "SUPPORT", "WORK", "FETCH", "DOCILE",
         "RETURN_HOME", "GUARD"]


def boot1_commands():
    c = ["forceload add -48 -48 48 48", "time set noon",
         "fill -24 99 -24 24 99 24 minecraft:stone", "fill -24 100 -24 24 110 24 minecraft:air",
         "kill @e[type=!minecraft:player]"]
    for i, role in enumerate(ROLES):
        x, z = -12 + (i % 5) * 6, -8 + (i // 5) * 8
        nbt = (f'{{Owner:{OWNER},CustomName:"pt_{role.lower()}",PersistenceRequired:1b,CatLevel:{5 + i * 3},'
               f'CatRole:"{role}",CatModeName:"{MODES[i]}",GuardPost:[I;{x},100,{z}],ModeAnchor:[I;{x},100,{z}],'
               f'AbilitySlot1:"{SKILLS[i % len(SKILLS)]}",AbilitySlot2:"{SKILLS[(i + 4) % len(SKILLS)]}",'
               f'AbilitySlot3:"{SKILLS[(i + 8) % len(SKILLS)]}",AbilityUltimate:"{ULTS[i % len(ULTS)]}",Energy:100}}')
        c.append(f"summon kittytalents:talented_cat {x} 100 {z} {nbt}")
    c += ["wait 3",
          "execute positioned 0 100 0 run summon minecraft:zombie ~4 ~ ~4",
          "execute positioned 0 100 0 run summon minecraft:skeleton ~-6 ~ ~5",
          "execute positioned 0 100 0 run summon minecraft:spider ~6 ~ ~-6",
          "execute positioned 0 100 0 run summon minecraft:husk ~-4 ~ ~-4",
          "execute positioned 0 100 0 run summon minecraft:witch ~8 ~ ~0",
          "execute positioned 0 100 0 run summon minecraft:pillager ~-8 ~ ~0",
          "execute positioned 0 100 0 run summon minecraft:creeper ~0 ~ ~10",
          "tick sprint 1200", "wait 25",
          # the cats should have dealt with the mobs (creeper may have exploded; witch/pillager are ranged)
          *[f"execute unless entity @e[type=minecraft:{m},distance=..40] positioned 0 100 0 run say PT_{m.upper()}_GONE"
            for m in ("zombie", "skeleton", "spider", "husk", "witch", "pillager", "creeper")],
          *[f"execute if entity @e[type=minecraft:{m}] run say PT_{m.upper()}_STILL_ALIVE"
            for m in ("zombie", "skeleton", "spider", "husk", "witch", "pillager", "creeper")],
          "kittytalents audit", "wait 5",
          "kittytalents nekonight start", "wait 2", "kittytalents nekonight status", "tick sprint 600", "wait 15",
          "kittytalents nekonight status",
          "kittytalents nekonight stop",
          "kittytalents tuning changed",
          "reload", "wait 8",
          # damage every cat hard so the downed / bleed-out path runs
          "execute as @e[type=kittytalents:talented_cat] run damage @s 200 minecraft:generic",
          "tick sprint 400", "wait 10",
          "execute as @e[type=kittytalents:talented_cat] run data get entity @s Incapacitated",
          "say PT_CATS_ALIVE_BEFORE_SAVE",
          "execute if entity @e[type=kittytalents:talented_cat] run say PT_HAS_CATS",
          "save-all flush", "wait 5"]
    return c


def boot2_commands():
    return ["wait 5",
            "execute if entity @e[type=kittytalents:talented_cat,name=pt_tank] run say PT_TANK_RELOADED",
            "execute if entity @e[type=kittytalents:talented_cat,name=pt_mage] run say PT_MAGE_RELOADED",
            "data get entity @e[type=kittytalents:talented_cat,name=pt_mage,limit=1] CatRole",
            "data get entity @e[type=kittytalents:talented_cat,name=pt_mage,limit=1] AbilityUltimate",
            "tick sprint 600", "wait 15",
            "kittytalents audit", "wait 5"]


def boot(commands, log_path, timeout=900):
    env = dict(os.environ, JAVA_HOME=JAVA_HOME)
    proc = subprocess.Popen([GRADLE, TASK, "--no-configuration-cache", "-q"], cwd=ROOT, env=env,
                            stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True,
                            encoding="utf-8", errors="replace")
    lines, up, failed = [], threading.Event(), threading.Event()

    def reader():
        with log_path.open("w", encoding="utf-8") as f:
            for line in proc.stdout:
                f.write(line); f.flush(); lines.append(line)
                if "Done (" in line and "For help" in line:
                    up.set()
                if any(s in line for s in ("Failed to start the minecraft server", "Mod Loading has failed",
                                           "Failed to load registries")):
                    failed.set()

    threading.Thread(target=reader, daemon=True).start()
    start = time.time()
    while not up.is_set() and not failed.is_set() and proc.poll() is None and time.time() - start < timeout:
        time.sleep(1)
    if not up.is_set():
        print(f"{log_path.name}: server did NOT start")
        if proc.poll() is None:
            subprocess.run(["taskkill", "/F", "/T", "/PID", str(proc.pid)], capture_output=True)
        return lines, False
    print(f"{log_path.name}: up after {time.time() - start:.0f}s")
    for cmd in commands:
        if cmd.startswith("wait "):
            time.sleep(int(cmd.split()[1])); continue
        proc.stdin.write(cmd + "\n"); proc.stdin.flush(); time.sleep(0.4)
    proc.stdin.write("stop\n"); proc.stdin.flush()
    try:
        proc.wait(180)
    except subprocess.TimeoutExpired:
        subprocess.run(["taskkill", "/F", "/T", "/PID", str(proc.pid)], capture_output=True)
    time.sleep(1)
    return lines, True


PROBLEM = re.compile(r"exception|\bERROR\b|/ERROR\]|Unknown or incomplete command|Incorrect argument|Failed|"
                     r"Can't keep up|Error|Couldn't|Invalid", re.I)


def report(lines, name):
    bad = [l.rstrip() for l in lines if PROBLEM.search(l)
           and "Can't keep up" not in l]  # tick sprint makes the watchdog chatty; not a bug
    interesting = [l.rstrip() for l in lines if re.search(r"PT_|Kitty Talents|audit|PASS|FAIL|CatRole|AbilityUltimate|"
                                                          r"Summoned|Neko Night|values changed|entity data", l)]
    print(f"--- {name}: {len(bad)} problem lines")
    for l in bad[:80]:
        print("  !", l[:400].encode("ascii", "replace").decode())
    print(f"--- {name}: highlights")
    for l in interesting[:120]:
        print("   ", l[:300].encode("ascii", "replace").decode())
    return not bad


if __name__ == "__main__":
    l1, ok1 = boot(boot1_commands(), ROOT / "build/playtest_boot1.log")
    clean1 = report(l1, "boot 1") if ok1 else False
    l2, ok2 = boot(boot2_commands(), ROOT / "build/playtest_boot2.log")
    clean2 = report(l2, "boot 2") if ok2 else False
    print("RESULT:", "CLEAN" if (clean1 and clean2) else "PROBLEMS")
