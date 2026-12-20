# Kitty Talents on Minecraft 26.3 (Fabric)

> **Minecraft 26.3 (Wilderness Bound) · Fabric · Java 25.** Branch `mc-26.3-fabric`. The 1.20.1 version stays on `main`.

This is a Fabric 26.3 port of **Kitty Talents 6.1.0**. The talents, worker jobs, combat, Twine, cat care, blocks,
companion screens, cinematics, Producer Stick recovery and modded armor rendering match 6.1.0; the loader layer uses
Fabric API and small platform shims under `com.kittytalents.platform`.

## What's included up to 6.1.0

- **5.1–5.3:** Smelter Upgrade (`upgrade_smelter`), habitat catalysts and multi-output rolling, morning gift guards, portal follower transfer, `GUARD_BASE` patrol/perch/defense AI, `CARE`/`RESET_STATS` co-owner permissions, Advanced Netherite cat armor textures, and improved Habitat screen energy bar and tooltips.
- **6.0–6.0.1:** Cinematics, Impact Frames, Cutscene Director, Cat Emotes (`H` key + `/ktcinematics`, `/ktemote`), Tactical Visor / Kitsune Mask / Combat Bandana accessories, Captain Focus-Fire squad combos, wall-safe targeting, smooth AI speed easing, Nine Lives / Guardian Revive triggers, and packet title clamping.
- **6.1.0:**
  - Armor enchantments work natively on 26.3 (`EnchantmentHelper.runIterationOnEquipment` reads `getItemBySlot`); removed gear double-counting and flat `+4` weapon bonus; applied full 6.1.0 combat rebalance.
  - Modded armor and resource-pack retextures on cats via `DataComponents.EQUIPPABLE`, `EquipmentAssetManager`, and `CatArmorUvRemap`.
  - Cross-dimension Producer Stick (`To Self` / `To Bed`) with zero-loss `Rebuild` from `CatDirectory` snapshots and `KTGeneration` anti-duplication tombstones.
  - Safe removal fixes: late-loading Habitats release housed cats in removal mode and forced chunks are released on server stop.

## Build

```
JAVA_HOME=<JDK 25> ./gradlew build test   # build/libs/kittytalents-fabric-26.3-6.1.0+fabric.jar
./gradlew runServer                       # dev server in run-server/
```

## Not ported (left out of this build)

- **GeckoLib 4 runtime dependency.** `GeckoLibReloadBridge` drives all 13 skeletal animation clips procedurally on
  `KTCatModel` directly (gated behind Cat Animations, default OFF), with classic gun recoil/reload fallbacks.
- **TacZ, Curios, JEI, Jade, Create and Farmer's Delight integrations.** The hooks are inert stubs.
- **The in-game GameTests** and developer render/screenshot harnesses.
- **The Patchouli handbook.**

*This mod was created with AI.*
