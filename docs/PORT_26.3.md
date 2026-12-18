# Kitty Talents on Minecraft 26.3

> **Minecraft 26.3 (Wilderness Bound) · Forge 66.1.8 · Java 25.** Branch `mc-26.3`. The 1.20.1 version stays on `main`.

This is a port of Kitty Talents 5.0.2 from Forge 1.20.1 to Forge 26.3. The talents, worker jobs, combat, Twine, cat
care, blocks and companion screens are the same mod; the code underneath was moved to the new Minecraft APIs.

## Build

```
JAVA_HOME=<JDK 25> ./gradlew build        # build/libs/kittytalents-26.3-<version>.jar
./gradlew runServer                       # dev server in run-server/
./gradlew runClient -PtestWorld=<save>    # dev client, optionally straight into run/saves/<save>
```

`tools/port263/` holds the scripts that did the mechanical part of the port (renames, NBT and save changes, recipes,
screens, render layers, data files). They were run once against this branch and are kept for reference.

## How it was tested

- `./gradlew build`: compiles, 31/31 unit tests pass.
- Dev server (`tools/port263/drive_server.py`): boots in about 15 s, loads all 17 skins, recipes, loot tables,
  advancements and spawn rules, summons and saves Talented Cats, and `/kittytalents audit` passes 18/18.
- Dev client (`./gradlew runClient -PtestWorld=world263 -PportCheck`): `client/PortCheck` joins a test world, takes
  screenshots of armored, accessorised, owned and kitten cats plus every companion screen tab, the Kitty Whistle and the
  Variant Chart, checks keyboard input on the companion screen, then quits. All of it rendered.

## What changed for players

- **Game rules** live in a registry now: `/gamerule kittytalents:cat_death`, `kittytalents:follower_limit`,
  `kittytalents:bleed_out_seconds` (1.20.1: `kittyTalentsCatDeath`, ...).
- **Accessory items** (hats, bowtie, wings, ...) show their flat item icon in inventories. On the cat they are still the
  3D models.
- **Cats wearing an Elytra** show it in its rest pose (it does not flap).
- **Spawn egg** uses the vanilla cat egg look.
- **Key bindings** are in their own "Kitty Talents" category, with the same default keys.
- **Datapack skins** that point at vanilla cat textures need the 26.x names (`minecraft:textures/entity/cat/cat_tabby.png`,
  not `tabby.png`); the built-in skins are updated.

## Not ported (left out of this build)

- **TacZ, Curios, JEI, Jade, Create and Farmer's Delight integrations.** The hooks are inert stubs: no 26.3 builds of
  those mods were targeted. Cats still use swords, tools and armor.
- **The in-game GameTests** (26.3 made game tests data-driven) and the developer render/screenshot harnesses.
- **The Patchouli handbook.**
- **Claim protection for worker cats.** Forge 66 removed FakePlayer, so worker cats no longer raise the player
  break/place events claim mods listen to. The `allowWorkerBlockBreaking` config still turns block breaking off.

## Saves

1.20.1 worlds are not supported. Mod data keeps its old keys (cats, blocks and world data save the same fields), but
this was only tested on fresh 26.3 worlds.

*This mod was created with AI.*
