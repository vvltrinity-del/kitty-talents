# Kitty Talents on Minecraft 26.3

> **Minecraft 26.3 (Wilderness Bound) · NeoForge 26.3.0.119 · Java 25.** Branch `mc-26.3-neoforge`. `main` is the 1.21.1 version.

This is a port of **Kitty Talents 6.1.3** to NeoForge 26.3. It started as a copy of the MinecraftForge 66 branch `mc-26.3`, which it replaces
(NeoForge can't load a MinecraftForge jar). The talents, worker jobs, combat, Twine, cat
care, blocks, companion screens, cinematics, Producer Stick recovery and modded armor rendering match the main version; the code
underneath was moved to the new Minecraft 26.3 APIs.

## What's included up to 6.1.3

- **5.1–5.3:** Smelter Upgrade (`upgrade_smelter`), habitat catalysts and multi-output rolling, morning gift guards, portal follower transfer, `GUARD_BASE` patrol/perch/defense AI, `CARE`/`RESET_STATS` co-owner permissions, Advanced Netherite cat armor textures, and improved Habitat screen energy bar and tooltips.
- **6.0–6.0.1:** Cinematics, Impact Frames, Cutscene Director, Cat Emotes (`H` key + `/ktcinematics`, `/ktemote`), Tactical Visor / Kitsune Mask / Combat Bandana accessories, Captain Focus-Fire squad combos, wall-safe targeting, smooth AI speed easing, Nine Lives / Guardian Revive triggers, and packet title clamping.
- **6.1.0:**
  - Armor enchantments work natively on 26.3 (`EnchantmentHelper.runIterationOnEquipment` reads `getItemBySlot`); removed gear double-counting and flat `+4` weapon bonus; applied full 6.1.0 combat rebalance.
  - Modded armor and resource-pack retextures on cats via `DataComponents.EQUIPPABLE`, `EquipmentAssetManager` (recoloured since 6.1.2, see below).
  - Cross-dimension Producer Stick (`To Self` / `To Bed`) with zero-loss `Rebuild` from `CatDirectory` snapshots and `KTGeneration` anti-duplication tombstones.
  - Safe removal fixes: late-loading Habitats release housed cats in removal mode and forced chunks are released on server stop.
- **6.1.1:** fixes for port bugs the 26.3 GameTests found (Producer Stick Rebuild on loaded cats, hit cooldown and dodge, kitten hitbox, Habitat extras, never-cast ability cooldowns); see `docs/CHANGELOG_6.1.1.md`.
- **6.1.2:** modded armor is the hand-made cat armor in that set's own colours (`CatArmorRecolor`), Neko Night buffs end at
  sunrise, blocks respond to an empty hand, safer menus, whole-body emotes; see `docs/CHANGELOG_6.1.2.md`.
- **6.1.3:** the bug hunt and playtest fixes, kittens take time, tap buttons; see `docs/CHANGELOG_6.1.3.md`.

## Build

```
JAVA_HOME=<JDK 25> ./gradlew build test   # build/libs/kittytalents-26.3-6.1.4.jar
./gradlew runServer                       # dev server in run-server/
./gradlew runClient -PtestWorld=<save>    # dev client, optionally straight into run/saves/<save>
```

`tools/port263/` holds the migration and server playtest scripts (`playtest_server.py`).

## How it was tested

- `./gradlew build`: compiles, unit tests pass.
- `./gradlew runGameTestServer`: the GameTest suite (342 tests, all but the TaCZ Warden arena) passes 342/342.
- `./gradlew runClient -PtestWorld=<save> -PportCheck [-PwithJade]`: clicks every tab, opens the screens, shows a working
  Incubator, sinks a Twined cat in a tank, and saves screenshots to `run/screenshots`.
- The first 26.3 port and its bugs (written on the MinecraftForge branch):
  `docs/notes/2026-12-20-gametests-26.3.md` for the list, how the tests are wired on 26.x, and how to run one test.
- **Block use, menus and emotes (22 December):** `docs/notes/2026-12-22-block-use-menus-emotes.md`.

## What changed for players

- **Game rules** live in a registry now: `/gamerule kittytalents:cat_death`, `kittytalents:follower_limit`,
  `kittytalents:bleed_out_seconds` (1.20.1: `kittyTalentsCatDeath`, ...).
- **Accessory items** (hats, bowtie, wings, visor, mask, bandana) show their flat item icon in inventories. On the cat
  they are still the 3D models.
- **Cats wearing an Elytra** show it in its rest pose (it does not flap).
- **Spawn egg** uses the vanilla cat egg look.
- **Key bindings** are in their own "Kitty Talents" category, with the same default keys (`H` opens the emote wheel).
- **Datapack skins** that point at vanilla cat textures need the 26.x names (`minecraft:textures/entity/cat/cat_tabby.png`,
  not `tabby.png`); the built-in skins are updated.

## Not ported (left out of this build)

- **GeckoLib 4 runtime dependency.** `GeckoLibReloadBridge` drives all 13 skeletal animation clips procedurally on
  `KTCatModel` directly (gated behind Cat Animations, default OFF), with classic gun recoil/reload fallbacks.
- **TacZ, Curios, JEI, Create and Farmer's Delight integrations.** The hooks are inert stubs: no 26.3 builds of
  those mods were targeted. Cats still use swords, tools and armor.
- **The developer render/screenshot harnesses**, and the two Warden arena GameTest classes (they need TaCZ).
- **The Patchouli handbook.**
- **Claim protection for worker cats.** Worker cats do not raise the player
  break/place events claim mods listen to. The `allowWorkerBlockBreaking` config still turns block breaking off.

## Saves

1.20.1 worlds are not supported. Mod data keeps its old keys (cats, blocks and world data save the same fields), but
this was only tested on fresh 26.3 worlds.

*This mod was created with AI.*
