# Kitty Talents 6.0.0 — Major Update Changelog

## Merged Cinematics, Impact Frames & GeckoLib 4 Skeletal Reloading
- **Unified Cinematics Engine (Default OFF, Live In-Game Toggles):** Merged `KittyTalentsCinematics` natively into `KittyTalents` — no separate JAR needed! All cinematic switches default to **OFF** and toggle live with zero game restart via **Pause -> Mods -> Kitty Talents -> Config** or `/ktcinematics`.
- **GeckoLib 4 Full 13-Clip Skeletal Cat Animations:** Upgraded all **13** cat action animations onto a genuine **GeckoLib 4** 12-bone skeletal rig (`geo/cat_reload_rig.geo.json` + `animations/cat_reload_rig.animation.json`) with stateless clip sampling so switching between attacks, reloads, and emotes is instant and distinct:
  - **3-Phase Tactical Gun Reload + 3D Magazine** (`textures/entity/cat_reload_mag.png`): planted hind legs, head cant, right paw mag eject & fresh mag slap into magwell, left paw bolt rack.
  - **Combat & Movement:** Claw swipe lunge, full pounce leap, crisp TaCZ gun recoil, dodge sidestep, elemental ability cast hover, and ascension levitation.
  - **Bond & Emotes:** Petting kneading ("making biscuits"), grooming, and all 4 distinct squad emotes (**Salute**, **Victory Flip**, **Happy Roll**, **Tactical Crouch**).
  - Optional GeckoLib 4 dependency — gracefully falls back to clean bone-only animations if GeckoLib is not installed.
- **Tuned Attack Impact Frames:** 2-beat anime ink/inverted flash, radial manga speedlines, directional claw/pounce/gun/arcane motifs, and configurable spacing cooldown (default `26` ticks / ~1.3s to prevent visual spam).

## New 6.0 Content Pillars
- **Ultimate Ability Cutscenes & Elemental Impact Frames:** All 8 Feline Ultimates (`Catnip Frenzy`, `Soul Flame Barrage`, `Apex Predator`, `Celestial Purr`, `Tempest Claws`, `Blizzard`, `Plague Bloom`, `Starfall`) trigger element-colored anime splash cutscenes, matching elemental Impact Frames, and casting levitation flourishes when Cinematics are enabled.
- **Captain Squad Combos & Tactical Focus-Fire:** When a Captain engages a Boss, elite foe (`40+` max HP), or any hostile while rallying, it marks the enemy for **Focus-Fire** (`Glowing` + golden-crimson target ring + 15s Captain cooldown), rallies nearby combat-ready squad cats within 24 blocks onto the target, and grants **+20% synchronized Focus-Fire damage** for 10 seconds.
- **3 New 3D Wearable Cosmetic Cat Accessories:**
  - **Tactical Cyber Visor** (`tactical_visor` — glowing emissive neon-cyan visor with targeting sensor)
  - **Shrine Kitsune Mask** (`kitsune_mask` — porcelain-white & vermilion fox mask with twin angled ears)
  - **Tactical Combat Bandana** (`combat_bandana` — crimson neck bandana with gold trim and swaying cloth tails)
- **4 Synced Cat Squad Emotes:** Press **H** (rebindable under `Cat Squad Emotes`) or run `/ktemote <salute|flip|roll|crouch>` to command nearby owned/trusted cats within 16 blocks to perform **Salute**, **Victory Flip**, **Happy Roll**, or **Tactical Crouch** together with particles and feline sound cues!

## Playtest Fixes & Stability
- **Calmer Companion Movement Speed Cap:** Soft-capped cat base movement speed (`0.45`) and AI speed (`0.48`) so stacked agility perks and gear no longer cause cats to overshoot waypoints or jitter.
- **Wall-Stuck Targeting Fix:** Cats no longer lock onto unreachable mobs sealed behind solid walls, and abandon blocked targets cleanly instead of running into walls.
- **Apothecat Ascension Cutscene Fix:** Strictly fires only on rarity tier upgrades (including `ANCIENT`) so renaming a cat never retriggers the ascension animation.
- **Network Protocol v5:** Added `PacketCinematicEvent` and `PacketCatEmote` on the unified channel.
