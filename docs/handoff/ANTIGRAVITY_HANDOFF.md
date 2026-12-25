# Handoff to Antigravity: finish Kitty Talents 6.1.0 in 3 commits, then commit everything left

> **Update 2026-12-24 (Claude): the repository has three branches now, all at 6.1.2.** `main` is Minecraft 1.21.1
> (NeoForge), `mc-26.3-neoforge` is NeoForge and `mc-26.3-fabric` is Fabric. The 1.20.1 code ended at `v6.1.1`; its last commit is
> `7761944`, still in `main`'s history. See `docs/notes/2026-12-24-6.1.2.md`.
>
> **Update 2026-12-20 (Claude): 6.1.1 released for all three builds; the steps below are done.** `main`,
> `mc-26.3` and `mc-26.3-fabric` are at 6.1.1 and pushed. The 1.20.1 GameTest suite was ported to 26.3 and passes
> 245/245 on Forge and Fabric; it found port bugs in Gemini's 26.3 work, fixed in 6.1.1 (`docs/CHANGELOG_6.1.1.md`).
> The bugged 26.3 jars were removed from the v6.1.0 release. How the 26.3 tests work and what each fix was:
> `docs/notes/2026-12-20-gametests-26.3.md` on `mc-26.3` and `docs/notes/2026-12-20-gametests-26.3-fabric.md` on
> `mc-26.3-fabric`. On `main`, 6.1.1 fixes never-cast ability cooldowns (`CatCombatState.NEVER_CAST`) and the audit's
> Cat Mode check. Rule for 26.3 work: run `./gradlew runGameTestServer` on both branches before calling it done.

Written 2026-12-19. You are picking up the work from Claude Code. Do the steps in order. Every step ends with a check
you must run before going on. If a check fails, fix the cause; never skip it or weaken the test.

## Ground rules

- **Toolchain.** Forge 1.20.1 (47.3.0), Java 17. In a POSIX shell:
  `export JAVA_HOME="C:/Users/VivianV/.gradle/jdks/eclipse_adoptium-17-amd64-windows/jdk-17.0.21.1+2"`, then
  `./gradlew <tasks> --offline -q`.
- **Full check** = `./gradlew compileJava test runGameTestServer --offline -q`, which must end with
  "All N required tests passed". The Warden arena tests run only with `-PwardenArena` and are not part of it.
- **Git.** Never force-push, never rewrite pushed history, never merge into `main` yourself: open a pull request and
  let Vivian merge it. Don't stash (the stash is shared by every worktree); use a WIP commit instead.
- **Don't touch** `master` and `5.0` (old local branches) or anything under `run*/` and `build/`.
- Keep the style already in the code: short comments that explain *why*, a GameTest for every bug fix.

## Where things stand

### Kitty Talents (`scratch/KittyTalents`, GitHub `vvltrinity-del/kitty-talents`)

| Branch / worktree | State |
|---|---|
| `main` (`d348316`) | 6.0.1 + PR #1 and PR #2 (enchantments on cats, combat rebalance). `gradle.properties` still says `mod_version=6.0.1`; `docs/CHANGELOG_6.1.0.md` is marked **draft**. |
| `claude/modded-armor-textures` (pushed, `105a63c`), the main checkout | 5 commits ahead of `main`: modded armor / resource-pack retextures on cats, opt-in Warden arena test, dashboard collector + live viewer, cat uninstall fixes with a full-path GameTest. **This is the 6.1.0 branch.** |
| `claude/determined-banach-c99089` (`21ce2d3`, local only), worktree `.claude/worktrees/determined-banach-c99089` | One commit, finished by Gemini: Producer Stick across dimensions + zero-loss cat Rebuild, 10 GameTests, changelog entry; 243/243 GameTests passed on a fresh world. Clean, not pushed. Not on any other branch yet. |
| `mc-26.3` (worktree `scratch/KittyTalents-26.3`) | Clean, pushed. |
| `mc-26.3-fabric` (worktree `scratch/KittyTalents-26.3-fabric`) | **61 uncommitted files**, Fabric 26.3 port WIP; does not compile. |
| detached worktree in Claude's scratchpad (`.../scratchpad/kt-main`) | Temporary build copy of `main`. Remove it (see "Everything left"). |

Known test issue: tests fail at random when `run-gametest/world` is reused between runs (details in Commit 2).

### Kitty Talents DMZ, "DMK" (`scratch/KittyTalentsDMZ`, local git only, no remote)

| Branch / worktree | State |
|---|---|
| `main` (`22fa9de`) | DMK 1.1.0. |
| `wave1/cat-progression` (`b1332d4`), the main checkout | DMK 1.2.0: per-cat DMZ sheets, real techniques, pod shoulder ride (merged from `feature/pod-shoulder`), Dummies compat, dist script. Clean. Not merged to `main`. |
| `feature/pod-shoulder` (worktree `scratch/KittyTalentsDMZ-pod`) | Already merged into `wave1/cat-progression`. |
| `races/models` (worktree `scratch/KittyTalentsDMZ-races`, based on the **1.0.0** baseline `a30146f`) | Uncommitted, partial output of a stopped race-model run: `client/race/*` (15 classes for a data-driven race renderer), `docs/race_model_spec.md`, `docs/race_art_bible.md`, `tools/render/`, client tests, a `DmzClientEvents.java` edit, and `build.gradle` bumped to KT 6.0.1. **Never compiled or tested.** |

---

## Commit 1: bring in the Producer Stick and cat Rebuild

On `claude/modded-armor-textures` in the main KT checkout:

```sh
git cherry-pick 21ce2d3
```

Expect conflicts in these three files, which both sides changed. Keep both sides' behaviour:

- `core/VanillaRevert.java`: keep `onServerStopping` (it releases force-loaded chunks) **and** the Rebuild branch's
  "forget reverted cats" lines.
- `block/KittyHabitatBlockEntity.java`: keep the removal-mode release at the top of `tick()` **and** the Rebuild
  branch's generation-tombstone code.
- `test/KittyCombatAuditGameTests.java`: keep the `kttest_` filter in `testAbilityCatalogIsConsistent` **and** the
  Rebuild branch's changes.
- `docs/CHANGELOG_6.1.0.md`: keep every section.

Watch the interaction: Rebuild adds generation tombstones (`KTGeneration`) that stop stale copies from coming back.
Uninstall/reinstall must still bring back the *same* cat. `testUninstallReinstallCommands` and
`testVanillaRevertRoundTrip` must both pass. If a tombstone blocks a reinstall, fix the tombstone check; don't
loosen the test.

**Check:** delete `run-gametest/world`, then run the full check. It must pass, including all 10 `KittyProducerStickGameTests`. Then
`git cherry-pick --continue`, which keeps the original message and attribution.

## Commit 2: start every GameTest run from a fresh world

The real cause of the "flaky" tests is that `run-gametest/world` is kept between runs, so entities from earlier runs
pile up (Gemini found this too, with the leftover leads). Claude checked it on 2026-12-19: a fresh world passed
**236/236**, including `testTrustedCaptainsDontCountTowardYourOwn`. The very next run on the same world failed
`kittycombat.twine_cast_shadow_strike`. Before that, the Captain test failed in 2 of 3 runs on the old world.

Fix it in the build so nobody has to remember to wipe the world by hand:
1. In `build.gradle`, make `runGameTestServer` delete `run-gametest/world` before it starts, e.g.
   ```groovy
   tasks.matching { it.name == 'runGameTestServer' }.configureEach {
       doFirst { delete file('run-gametest/world') } // leftovers from earlier runs make tests flaky
   }
   ```
   Keep `run-gametest/` itself; it holds the logs that `tools/dashboard/collect.py` reads.
2. Optional hardening, only if it stays small: in `TalentedCat.promoteToCaptain()`, read the previous Captain's UUID
   from `CaptainRecord` *before* `set(...)` and clear that cat's flag via `ServerLevel.getEntity(UUID)`, keeping the
   existing scan. This covers a previous Captain the section scan can't see. Don't change any test assertions.

**Check:** run `runGameTestServer` **3 times in a row** without wiping anything by hand; every run must say "All N
required tests passed". Commit:

```
Start every GameTest run from a fresh world

run-gametest/world was kept between runs, so entities from earlier runs piled
up and made Captain, twine and Rebuild tests fail at random. The run now
deletes the world first.
```

## Commit 3: release 6.1.0

1. `gradle.properties`: `mod_version=6.1.0`. Make sure `mods.toml` uses `${mod_version}`, and check whether
   anything else hard-codes `6.0.1`: `grep -rn "6\.0\.1" --include=*.toml --include=*.json --include=*.md . | grep -v CHANGELOG`.
   DMK's `mods.toml` range is `[6.0.1,)`, so 6.1.0 still satisfies it.
2. `docs/CHANGELOG_6.1.0.md`: drop "(draft)" and add a section for each of these:
   - **Modded armor on cats** (`9eddce8`): modded armor and resource-pack retextures now show on cats.
   - **Safe removal fixes** (`666bca3`): far-away Habitat cats are no longer lost on uninstall, and force-loaded
     chunks no longer stay forced if the world closes early.
   - **Test reliability** (Commit 2): GameTest runs start from a fresh world.
   - **For developers**: the opt-in Warden arena stress test (`-PwardenArena`) and `tools/dashboard/`
     (`collect.py`, `live.py`). These are not part of the jar.
   - The Producer Stick / Rebuild section is already there from Commit 1.
3. README / `docs/curseforge/description.md`: update any "latest version" line, and mention cross-dimension
   conducting and Rebuild under the Producer Stick.
4. Build: `./gradlew build --offline -q`, which must produce `build/libs/kittytalents-6.1.0.jar`.

**Check:** full check passes, and the jar exists. Commit `Kitty Talents 6.1.0`, then:

```sh
git push
gh pr create --base main --head claude/modded-armor-textures --title "Kitty Talents 6.1.0" --body "<summary of the changelog>"
```

Stop there; Vivian reviews and merges. After the merge, DMK needs a rebuild against the new jar: copy
`kittytalents-6.1.0.jar` into `KittyTalentsDMZ/libs/`, bump DMK's `blank:kittytalents:` dependency to 6.1.0, and run
DMK's full check. "All 18 required tests passed" is the baseline; 1.2.0 may have more tests.

---

## Everything left: commit it all

Do these after the 3 commits. Each one is a WIP commit on its own branch, so nothing is lost and nothing broken lands
on a release branch.

1. **Fabric 26.3 port** (`scratch/KittyTalents-26.3-fabric`, branch `mc-26.3-fabric`):
   ```sh
   git add -A
   git status            # look over the list: no build/, run/, .gradle/, logs or jars
   git commit -m "WIP Fabric 26.3 port: platform layer, client networking, access widener (does not compile yet)"
   git push
   ```
   Put the current compile error count in the message body: `./gradlew compileJava 2>&1 | grep -c "error:"`.

2. **DMK race models** (`scratch/KittyTalentsDMZ-races`, branch `races/models`). Local only; DMK has no remote.
   ```sh
   git add -A
   git status            # libs/*.jar is gitignored; keep it out
   git commit -m "WIP data-driven race models: spec, art bible, renderer classes, render tool (unverified)"
   ```
   Then run `./gradlew compileJava --offline -q` and record the result in a second commit's message, or in
   `docs/race_model_spec.md` under "Status". Don't merge it anywhere: it is based on 1.0.0 and needs a rebase onto
   `wave1/cat-progression` later, with the old `DmzRaceMorphologyLayer` replaced.

3. **DMK 1.2.0 to main.** Only if Vivian says yes: `git -C KittyTalentsDMZ checkout main && git merge --no-ff wave1/cat-progression`.
   Otherwise leave it; the work is safe on its branch.

4. **Clean-up.**
   - `git worktree remove "C:/Users/VivianV/AppData/Local/Temp/claude/s/199526046788/scratchpad/kt-main"` (from the
     KT repo). If the folder is already gone, run `git worktree prune` instead.
   - Once Commit 1 is in, the `determined-banach` branch is redundant. Ask before deleting it:
     `git worktree remove .claude/worktrees/determined-banach-c99089 && git branch -d claude/determined-banach-c99089`.

5. **Final sweep.** Every worktree should be clean:
   ```sh
   for d in KittyTalents KittyTalents-26.3 KittyTalents-26.3-fabric KittyTalentsDMZ KittyTalentsDMZ-pod KittyTalentsDMZ-races; do
     echo "== $d"; git -C "C:/Users/VivianV/.gemini/antigravity/scratch/$d" status --short; done
   ```

## Not yours to decide: ask Vivian

- DMK: the real DMZ form-unlock rule, the bond growth pace, and Agile Feline Guard scaling.
- DMK expansion (transformations, training, flight/combat AI, cutscenes, with Blender-checked assets): planned, not started.
- Whether to resume the stopped race-model run or continue it by hand from the WIP commit.
- Merging the 6.1.0 PR, and DMK 1.2.0 into DMK `main`.

## When you're done

Reply with: the 3 commit hashes, the PR link, the result of each check (test counts), the WIP commit hashes, and
anything you skipped and why.
