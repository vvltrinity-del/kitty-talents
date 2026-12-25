"""Collects the data behind the "Kitty Talents mission control" dashboard.

Reads (never writes) the Kitty Talents repos and side projects next to this repo, the GitHub pull requests through
the `gh` CLI, the Prism Launcher playtest instances, and the GameTest / Warden arena reports under run-gametest/.
Writes one JSON file per dataset, {rows, meta}, to tools/dashboard/out/. Rerun it, then re-upload the files.

    python tools/dashboard/collect.py
"""
import json
import os
import re
import subprocess
import sys
from datetime import datetime, timezone
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parent.parent                    # .../scratch/KittyTalents
SCRATCH = REPO.parent                        # .../scratch
OUT = HERE / "out"
PRISM = Path(os.environ.get("APPDATA", "")) / "PrismLauncher" / "instances"

# name, folder, kind, description
PROJECTS = [
    ("Kitty Talents", "KittyTalents", "main mod", "The core mod (NeoForge 1.21.1)"),
    ("Kitty Talents 1.21.1 fixes", "KittyTalents-1.21.1", "bug fixes", "NeoForge 1.21.1 bug fixes, not merged into main"),
    ("Kitty Talents 1.21.1 Fabric", "KittyTalents-1.21.1-fabric", "port", "mc-1.21.1-fabric branch: Fabric for Minecraft 1.21.1"),
    ("Kitty Talents 1.20.1", "KittyTalents-1.20.1", "port", "mc-1.20.1 branch: Forge for Minecraft 1.20.1"),
    ("Kitty Talents 1.20.1 Fabric", "KittyTalents-1.20.1-fabric", "port", "mc-1.20.1-fabric branch: Fabric for Minecraft 1.20.1"),
    ("Kitty Talents 26.3 NeoForge", "KittyTalents-26.3-neoforge", "port", "mc-26.3-neoforge branch: NeoForge for Minecraft 26.3"),
    ("Kitty Talents 26.3 Fabric", "KittyTalents-26.3-fabric", "port", "mc-26.3-fabric branch: Fabric for Minecraft 26.3"),
    ("Kitty Talents Compat", "KittyTalentsCompat", "add-on", "Integrations: Apotheosis, TaCZ, Curios, FTB and 20+ more"),
    ("Kitty Talents Compat 1.21.1", "KittyTalentsCompat-1.21.1", "port", "mc-1.21.1 branch: Compat for NeoForge 1.21.1"),
    ("Kitty Talents Cinematics", "KittyTalentsCinematics", "add-on (merged)", "Standalone cinematics mod, merged into 6.0.0"),
    ("Dragon Mine Kitties", "KittyTalentsDMZ", "add-on", "DragonMineZ crossover add-on"),
    ("KTACZ Core", "KTACZCore", "modpack core", "Core mod for the KTACZ modpack"),
    ("Rabbit Talents 26.3", "RabbitTalents-26.3", "spin-off", "Rabbit spin-off on Minecraft 26.3"),
]
PLAYTEST_MATCH = re.compile(r"ktacz|kitty|rabbit", re.I)
KITTY_JAR = re.compile(r"^(kittytalents|kittytalentscompat|kittytalentscinematics|kittytalents_dmz|ktacz_core|rabbittalents)-([\w.+-]+)\.jar$", re.I)


def run(cmd, cwd=None):
    r = subprocess.run(cmd, cwd=cwd, capture_output=True, text=True, encoding="utf-8", errors="replace")
    return r.stdout if r.returncode == 0 else ""


def iso(ts):
    return datetime.fromtimestamp(ts, tz=timezone.utc).isoformat(timespec="seconds")


def props(folder):
    p = folder / "gradle.properties"
    out = {}
    if p.exists():
        for line in p.read_text(encoding="utf-8", errors="replace").splitlines():
            if "=" in line and not line.lstrip().startswith("#"):
                k, v = line.split("=", 1)
                out[k.strip()] = v.strip()
    return out


def java_stats(folder):
    files = lines = 0
    newest = 0.0
    src = folder / "src"
    for p in src.rglob("*.java") if src.exists() else []:
        files += 1
        try:
            lines += sum(1 for _ in p.open(encoding="utf-8", errors="replace"))
            newest = max(newest, p.stat().st_mtime)
        except OSError:
            pass
    return files, lines, newest


def is_git(folder):
    return bool(run(["git", "rev-parse", "--git-dir"], cwd=folder))


def branch_of(folder):
    return run(["git", "rev-parse", "--abbrev-ref", "HEAD"], cwd=folder).strip()


def kt_worktrees():
    """Folders that are worktrees of the main repo, as {branch: project name}."""
    common = (SCRATCH / "KittyTalents" / ".git").resolve()
    out = {}
    for name, folder_name, *_ in PROJECTS:
        f = SCRATCH / folder_name
        if folder_name == "KittyTalents" or not f.exists() or not is_git(f):
            continue
        if (f / run(["git", "rev-parse", "--git-common-dir"], cwd=f).strip()).resolve() == common:
            out[branch_of(f)] = name
    return out


def projects():
    rows = []
    for name, folder_name, kind, desc in PROJECTS:
        f = SCRATCH / folder_name
        if not f.exists():
            continue
        pr = props(f)
        files, lines, newest = java_stats(f)
        row = {"project": name, "folder": folder_name, "kind": kind, "description": desc,
               "minecraft_version": pr.get("minecraft_version"), "mod_version": pr.get("mod_version"),
               "java_files": files, "java_lines": lines, "has_git": False, "branch": None, "commits": None,
               "uncommitted_files": None, "last_commit": None, "last_change": iso(newest) if newest else None,
               "remote": None}
        if is_git(f):
            status = run(["git", "status", "--porcelain"], cwd=f).splitlines()
            remote = run(["git", "remote", "get-url", "origin"], cwd=f).strip()
            last = run(["git", "log", "-1", "--format=%cI"], cwd=f).strip()
            row.update(has_git=True, branch=run(["git", "rev-parse", "--abbrev-ref", "HEAD"], cwd=f).strip(),
                       commits=int(run(["git", "rev-list", "--count", "HEAD"], cwd=f).strip() or 0),
                       uncommitted_files=len(status), last_commit=last or None,
                       remote=re.sub(r"^https://github.com/|\.git$", "", remote) or None)
            if last and (not row["last_change"] or last > row["last_change"]):
                row["last_change"] = datetime.fromisoformat(last).astimezone(timezone.utc).isoformat(timespec="seconds")
        rows.append(row)
    return rows


LOG_FMT = "%x1e%H%x1f%h%x1f%cI%x1f%an%x1f%s"


def parse_log(text, project, branch):
    rows = []
    for chunk in text.split("\x1e")[1:]:
        head, _, stats = chunk.partition("\n")
        full, short, date, author, subject = head.split("\x1f")
        files = ins = dels = 0
        for line in stats.splitlines():
            parts = line.split("\t")
            if len(parts) == 3:
                files += 1
                ins += int(parts[0]) if parts[0].isdigit() else 0
                dels += int(parts[1]) if parts[1].isdigit() else 0
        m = re.search(r"\b(\d+\.\d+(?:\.\d+)?)\b", subject)
        rows.append({"project": project, "branch": branch, "hash": short, "full_hash": full,
                     "date": datetime.fromisoformat(date).astimezone(timezone.utc).isoformat(timespec="seconds"),
                     "author": author, "subject": subject, "version": m.group(1) if m else None,
                     "files_changed": files, "insertions": ins, "deletions": dels, "lines_changed": ins + dels})
    return rows


def commits():
    rows, seen = [], set()
    main = SCRATCH / "KittyTalents"
    ports = kt_worktrees()
    if is_git(main):
        run(["git", "fetch", "--quiet", "origin"], cwd=main)
        refs = [("main", "main", "Kitty Talents")]
        refs += [(f"main..{branch}", branch, project) for branch, project in ports.items()]
        for ref in run(["git", "for-each-ref", "--format=%(refname:short)", "refs/remotes/origin/"], cwd=main).split():
            if ref not in ("origin/main", "origin/HEAD", "origin") and not ref.endswith("/HEAD"):
                branch = ref.removeprefix("origin/")
                refs.append((f"main..{ref}", branch, ports.get(branch, "Kitty Talents")))
        for rng, branch, project in refs:
            for r in parse_log(run(["git", "log", rng, f"--format={LOG_FMT}", "--numstat"], cwd=main), project, branch):
                if r["full_hash"] not in seen:
                    seen.add(r["full_hash"])
                    rows.append(r)
    for name, folder_name, *_ in PROJECTS:
        f = SCRATCH / folder_name
        if folder_name == "KittyTalents" or name in ports.values() or not f.exists() or not is_git(f):
            continue
        branch = run(["git", "rev-parse", "--abbrev-ref", "HEAD"], cwd=f).strip()
        for r in parse_log(run(["git", "log", f"--format={LOG_FMT}", "--numstat"], cwd=f), name, branch):
            if r["full_hash"] not in seen:
                seen.add(r["full_hash"])
                rows.append(r)
    for r in rows:
        del r["full_hash"]
    rows.sort(key=lambda r: r["date"], reverse=True)
    return rows


def pull_requests():
    rows, seen = [], set()
    for name, folder_name, *_ in PROJECTS:
        f = SCRATCH / folder_name
        if not f.exists() or not is_git(f):
            continue
        remote = run(["git", "remote", "get-url", "origin"], cwd=f).strip()
        if "github.com" not in remote or remote in seen:
            continue
        seen.add(remote)
        out = run(["gh", "pr", "list", "--state", "all", "--limit", "100", "--json",
                   "number,title,state,headRefName,createdAt,mergedAt,closedAt,additions,deletions,changedFiles,url"], cwd=f)
        for pr in json.loads(out or "[]"):
            rows.append({"project": name, "number": pr["number"], "title": pr["title"], "state": pr["state"].lower(),
                         "branch": pr["headRefName"], "created": pr["createdAt"], "merged": pr.get("mergedAt"),
                         "additions": pr["additions"], "deletions": pr["deletions"],
                         "files_changed": pr["changedFiles"], "url": pr["url"]})
    rows.sort(key=lambda r: r["created"], reverse=True)
    return rows


def playtests():
    rows = []
    if not PRISM.exists():
        return rows
    for inst in sorted(PRISM.iterdir()):
        cfg = inst / "instance.cfg"
        if not inst.is_dir() or not cfg.exists():
            continue
        c = {}
        for line in cfg.read_text(encoding="utf-8", errors="replace").splitlines():
            if "=" in line:
                k, v = line.split("=", 1)
                c[k] = v
        name = c.get("name", inst.name)
        if not PLAYTEST_MATCH.search(name):
            continue
        mc = inst / "minecraft" if (inst / "minecraft").exists() else inst / ".minecraft"
        mods = mc / "mods"
        jars = {}
        mod_count = 0
        if mods.exists():
            for j in mods.iterdir():
                if j.suffix == ".jar":
                    mod_count += 1
                    m = KITTY_JAR.match(j.name)
                    if m:
                        jars[m.group(1).lower()] = m.group(2)
        crashes = sorted((mc / "crash-reports").glob("crash-*.txt")) if (mc / "crash-reports").exists() else []
        mc_version = None
        pack = inst / "mmc-pack.json"
        if pack.exists():
            for comp in json.loads(pack.read_text(encoding="utf-8")).get("components", []):
                if comp.get("uid") == "net.minecraft":
                    mc_version = comp.get("version")
        launch = int(c.get("lastLaunchTime", "0") or 0)
        rows.append({"instance": name, "folder": inst.name, "minecraft_version": mc_version, "mod_count": mod_count,
                     "kittytalents": jars.get("kittytalents"), "compat": jars.get("kittytalentscompat"),
                     "cinematics": jars.get("kittytalentscinematics"), "dmz": jars.get("kittytalents_dmz"),
                     "ktacz_core": jars.get("ktacz_core"), "rabbittalents": jars.get("rabbittalents"),
                     "last_launch": iso(launch / 1000) if launch else None,
                     "hours_played": round(int(c.get("totalTimePlayed", "0") or 0) / 3600, 1),
                     "last_session_minutes": round(int(c.get("lastTimePlayed", "0") or 0) / 60, 1),
                     "crash_reports": len(crashes),
                     "last_crash": iso(crashes[-1].stat().st_mtime) if crashes else None})
    rows.sort(key=lambda r: r["last_launch"] or "", reverse=True)
    return rows


def test_runs():
    rows = []
    dmk = REPO.parent / "KittyTalentsDMZ"
    sources = [("Kitty Talents", p) for p in sorted((REPO / "run-gametest").glob("*.log"))]
    sources += [("Kitty Talents DMZ", p) for p in sorted(dmk.glob("run-gametest*.log"))]
    sources += [("Kitty Talents DMZ", p) for p in sorted((dmk / "run-gametest").glob("*.log"))]
    # The newest run of each suite in every folder, straight from the GameTest server's own log.
    for project, folder_name, *_ in PROJECTS:
        f = SCRATCH / folder_name
        for pattern in ("run-gametest*/logs/latest.log", "run-prod/gametest*/logs/latest.log"):
            sources += [(project, p) for p in sorted(f.glob(pattern))]
    for project, log in sources:
        text = log.read_text(encoding="utf-8", errors="replace")
        ok = re.search(r"All (\d+) required tests passed", text)
        bad = re.search(r"(\d+) required tests failed", text)
        if not ok and not bad:
            continue
        name = f"latest {log.parent.parent.name}" if log.stem == "latest" else log.stem
        rows.append({"run": f"{project}: {name}", "project": project, "finished": iso(log.stat().st_mtime),
                     "passed": int(ok.group(1)) if ok else None, "failed": int(bad.group(1)) if bad else 0,
                     "result": "pass" if ok else "fail",
                     "warden_arena": "WARDEN ARENA] RESULT" in text})
    rows.sort(key=lambda r: r["finished"], reverse=True)
    return rows


def warden_arena():
    rows = []
    rg = REPO / "run-gametest"
    for label, folder in (("Before 6.1 rebalance", rg / "before-6.1"), ("After 6.1 rebalance", rg)):
        for loadout in ("sword", "gun"):
            p = folder / f"warden_arena_{loadout}.txt"
            if not p.exists():
                continue
            t = p.read_text(encoding="utf-8", errors="replace")
            res = re.search(r"RESULT: (.+?) after ([\d.]+)s", t)
            dealt = re.search(r"\(([\d.]+) per second\)", t)
            taken = re.search(r"damage taken: (\d+) over (\d+) hits, biggest hit ([\d.]+), lowest HP ([\d.]+)", t)
            kills = re.search(r"killed by the cat: (\d+)", t)
            hp = re.search(r"max HP ([\d.]+)", t)
            rows.append({"build": label, "loadout": loadout, "run": f"{label} · {loadout}",
                         "outcome": res.group(1) if res else None,
                         "seconds": float(res.group(2)) if res else None,
                         "damage_per_second": float(dealt.group(1)) if dealt else None,
                         "damage_taken": int(taken.group(1)) if taken else None,
                         "hits_taken": int(taken.group(2)) if taken else None,
                         "biggest_hit": float(taken.group(3)) if taken else None,
                         "lowest_hp": float(taken.group(4)) if taken else None,
                         "max_hp": float(hp.group(1)) if hp else None,
                         "cat_kills": int(kills.group(1)) if kills else None,
                         "report_date": iso(p.stat().st_mtime)})
    return rows


def main():
    OUT.mkdir(exist_ok=True)
    code = Path(__file__).read_text(encoding="utf-8")
    now = datetime.now(timezone.utc).isoformat(timespec="seconds")
    sets = {
        "projects": (projects, "Git status, versions and Java size of each folder"),
        "commits": (commits, "git log --numstat of every branch (main, each version branch, origin/*) and side repo"),
        "pull_requests": (pull_requests, "gh pr list --state all for each GitHub repo"),
        "playtests": (playtests, "Prism Launcher instances: instance.cfg, mods/ jar names, crash-reports/"),
        "test_runs": (test_runs, "GameTest logs in each folder: run-gametest/*.log and the newest server log of each suite"),
        "warden_arena": (warden_arena, "run-gametest/warden_arena_*.txt and before-6.1/"),
    }
    for name, (fn, how) in sets.items():
        rows = fn()
        meta = [{"label": "collect.py", "value": code, "type": "code", "lang": "python"},
                {"label": "Input", "value": how}, {"label": "Collected", "value": now}]
        (OUT / f"{name}.json").write_text(json.dumps({"rows": rows, "meta": meta}, indent=1), encoding="utf-8")
        print(f"{name}: {len(rows)} rows")


if __name__ == "__main__":
    sys.exit(main())
