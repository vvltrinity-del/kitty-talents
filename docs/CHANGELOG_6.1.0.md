# Kitty Talents 6.1.0

## Enchantments now work on cats
- **Armor enchantments apply.** Protection, Fire / Blast / Projectile Protection and Thorns on a cat's armor used to do
  nothing: vanilla reads them from `getArmorSlots()` / `getAllSlots()`, and a cat's were always empty because its gear
  lives in `CatEquipment`. `TalentedCat` now returns its real armor and held items there.
- **Weapon post-hit enchantments apply.** The cat's melee hit now runs vanilla's post-hit enchantment step, so Bane of
  Arthropods slows and a target's Thorns hits back, like for any mob.
- New GameTests: `KittyEnchantGameTests` (Protection cuts damage, Thorns hurts attackers, gear is counted once).

## Bug fix: worn gear was counted twice
Vanilla already applies an armor piece's armor and toughness (and a weapon's attack damage) as attribute modifiers
through `getItemBySlot`. `updateAttributes` also added each armor piece's defense to the base value, so every piece
counted twice; on top of that, any held weapon gave a flat +4 damage besides its own attack damage. Both are removed.
This is the biggest single nerf: a cat in iron armor used to have the armor of netherite.

## Rebalance (all numbers are datapack-tunable defaults unless noted)
| What | Before | After |
|---|---|---|
| Health per cat level (code) | 0.6 | 0.5 |
| Production tier per step (health / armor / toughness / damage) (code) | 4 / 1 / 0.5 / 0.75 | 3 / 0.5 / 0.25 / 0.5 |
| Cat Armory: attack damage per rank | 2.5 | 1.5 |
| Feline Armor: armor / toughness per rank | 3 / 1.5 | 2 / 1 |
| Guardian Cat: damage cut per rank, floor | 12%, 40% taken | 6%, 70% taken |
| Feline Reflexes: parry chance per rank | 7% | 5% |
| Critical Claws: chance (base + per rank), crit x per rank | 10% + 8%, +0.2 | 5% + 5%, +0.1 |
| Claw combo steps 2 / 3 / 4, perfect timing (code) | 1.15 / 1.30 / 1.60, 1.25 | 1.10 / 1.20 / 1.40, 1.15 |
| Element super-effective / resisted (code) | 2.0x / 0.5x | 1.5x / 0.75x |
| Every ability and ultimate `damage_mult` | | 20% lower |

## What a maxed cat looks like now (estimates, not measured)
Level 100, Netherite tier, Feline Armor / Cat Armory / Guardian Cat / Critical Claws maxed, full Netherite armor and a
Netherite sword, Brave, Kindred bond:
- **Health** ~97 before role (was ~116). **Armor** still reaches the 30 cap; toughness ~19 (was capped at 20).
- **Claw hit** 25.6 attack damage (was 26.6 plus the double-counted sword and the flat +4, about 37.6). With the
  smaller combo, crit and element multipliers, average damage per claw against a weak-element foe drops to roughly a
  third, and ability damage to about 60% (lower attack x 20% lower multipliers).
- **A Warden swing (30)** lands for about 4.2 without enchanted armor (was 2.4 at most). With Protection IV on all four
  pieces it is about 1.5, because Protection now works too.
- The Warden arena test (`KittyWardenArenaGameTests`, local only) has not been rerun against these numbers.

## Producer Stick across dimensions and zero-loss Rebuild
- **Cross-dimension conducting (`To Self` and `To Bed`, both ways):** finds loaded cats in any dimension; for unloaded
  cats, checks owner permission before adding a region ticket in the cat's saved dimension and moves via
  `CatTeleport.moveTo`.
- **Zero-loss Rebuild from Cat Directory snapshots:** `CatDirectory` now stores each cat's full `saveWithoutId`
  snapshot (talents, gear, inventories, and add-on `ForgeData` such as DMK's `kittytalents_dmz`), refreshed on every
  server-side save. Owners can rebuild a cat whose dimension is missing or that cannot be found where it was saved
  (double-click confirm in `ProducerStickScreen`); a leashed cat hands back its lead as an item.
- **Anti-duplication tombstones:** Rebuilding increments the cat's `KTGeneration`; `CatRecovery` refuses older copies
  on join (even after the rebuilt cat dies), `CatCarrierItem` refuses stale copies, `KittyHabitatBlockEntity` drops
  cats rebuilt elsewhere, and `VanillaRevert` forgets reverted cats.
- **New GameTests:** `KittyProducerStickGameTests` (10 tests covering cross-dimension conduct, far-cat search,
  zero-loss rebuild with DMK data, tombstones, directory upkeep, list flags, and permission refusals).

## Modded armor on cats
- Modded armor pieces and resource-pack retextures now render properly on cats (`9eddce8`).

## Safe removal fixes
- Habitats that load while removal mode is on release their housed cat instead of losing it on uninstall (`666bca3`).
- Chunks force-loaded by `/kittytalents uninstall` are released when the server stops, so they no longer stay forced
  if the world closes early (`666bca3`).
- New end-to-end uninstall/reinstall GameTest coverage (`testUninstallReinstallCommands`).

## Test reliability
- `runGameTestServer` now deletes `run-gametest/world` before starting so leftover entities from earlier runs do not
  cause random failures in Captain, Twine, or Rebuild tests.

## For developers
- Added the opt-in Warden arena stress test (`-PwardenArena`) and `tools/dashboard/` (`collect.py`, `live.py`).
  These are not included in the release jar.
