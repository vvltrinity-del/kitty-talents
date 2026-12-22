# Kitty Talents on Minecraft 1.21.1

> **Minecraft 1.21.1 · NeoForge 21.1 · Java 21.** Branch `mc-1.21.1`. The 1.20.1 version stays on `main`.

A port of **Kitty Talents 6.1.1** from Forge 1.20.1, plus the cat armor recolour from `docs/CHANGELOG_6.1.2.md`. Talents, jobs, combat, Twine, breeding, blocks, screens,
cinematics and the Producer Stick are the same; the code underneath uses the NeoForge 1.21.1 APIs.

## Build and run

```
JAVA_HOME=<JDK 21> ./gradlew build        # build/libs/kittytalents-neoforge-1.21.1-6.1.1.jar
tools/run_gametests.sh                    # GameTests; -PwithCompat also loads the optional mods
./gradlew runClient                       # dev client
./gradlew runRenderMatrix -PrenderMods    # pictures of the cat looks (needs a save run-render/saves/render_world)
./gradlew runScreenShots                  # pictures of the screens (same save)
```

The optional mods (Curios, JEI, Jade, TaCZ, GeckoLib) download from Modrinth's Maven, so `libs/` is not used here.
A copy of `run-gametest/world` works as `render_world`.

## What changed for players

- **Do not open a 1.20.1 world with it.** Cats read their old save data, but Minecraft changed how items are stored and
  items inside cats, packs and blocks from 1.20.1 worlds were not checked.
- **Datapacks** use the 1.21 folders (`recipe`, `loot_table`, `advancement`, `tags/item`) and conditions
  (`neoforge:conditions`). Kitty Talents recipes accept results written with either `id` or `item`.

## Changes worth knowing in the code

- `util/HurtTiming`: NeoForge's incoming-damage event fires *before* the shield and the hurt cooldown, where Forge's
  hurt event fired after. Handlers with side effects ask `HurtTiming.lands(event)` first.
- `util/ItemNbt`, `util/NbtPos`, `util/Enchants`, `util/BlockUse`, `util/DistExecutor`: small stand-ins for what 1.21 removed.
- `test/TestPlayer`: GameTest player. NeoForge's own FakePlayer cannot ride and has no network channel.
- Persistent addon data moved from `ForgeData` to `NeoForgeData`; `TalentedCat.readAdditionalSaveData` carries the old tag over.
- `tools/port1211/`: the scripts that did the mechanical part. Kitty Talents Compat was ported with the same ones.

## Known TaCZ detail

TaCZ on 1.21.1 queues held guns and draws them with the world. Offscreen pictures miss them, so `RenderMatrix` turns
`EnableStaticItemGunVbo` off while it draws and then takes one in-world picture (`99_world_gun.png`) with it on.
Guns show in the world and in the companion screen.
