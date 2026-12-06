# Kitty Talents 5.3.0

> **Minecraft Forge 1.20.1** · Smarter base protection: a `Guard Base` whistle command, Captain priority on Cat Trees, patrols of 2 around your base and nearby Cat Trees, and dry-land targeting that ignores hole-trapped, out-of-bounds, and across-river mobs. Update the server and every client together.

## ✨ New
- **`Guard Base` whistle command.** Whistle nearby cats straight into protecting your Base Pin area (clears old guard posts, stands sitting cats up, and remembers which base they're guarding).
- **Captains take priority on Cat Trees.** When guarding or wandering near a Cat Tree, Captains claim it over normal cats (evicting non-Captains if needed) and hold the perch to spot and rally without patrol anchors interrupting them.
- **Patrols of 2 around your base and nearby Cat Trees.** Base patrols now team up in pairs of 2 and include dry spots beside Cat Trees inside the base and in/slightly beyond the cat's immediate vision (`12` blocks past the base border / `24` blocks around the cat).
- **Approximate in-base enemy awareness.** Base-guarding cats get an approximate dry-land position for valid enemies inside the base so they move to intercept intruders without requiring pinpoint line-of-sight.

## 🐛 Fixes
- **No staring at trapped mobs or wading across rivers.** Base guards ignore out-of-bounds mobs, mobs trapped in unfilled creeper holes or poorly covered pockets, and targets or patrol waypoints across water/rivers (solid dry bridges still work as crossings).

## 🔧 Under the hood
- Added `BaseTerrainSafety` (dry-land pathfinding, river/water avoidance, bridge crossing, bounded local BFS for hole/pocket detection) and `BaseDefense` (cached dry reachability, valid intruder lookup, approximate position estimation).
- Extended `BaseAreas` (`containsStrict`, `center`, `toAABB`, `distSqrTo`, `byId`, `nearestOrContaining`) and `TalentedCat` (`GuardedBaseId`, `WATER` malus `16.0F`, Cat Tree priority & investigation state).
- Updated `BasePatrol` (`TEAM_SIZE = 2`), `CatPerchGoal`, `CatHoldAnchorGoal`, `CatTargeting`, `CatTargetGoal`, `WhistleCommand.GUARD_BASE`, and `PacketWhistleCommand`.
- Added 6 GameTests in `KittyPassFourGameTests` (`225` GameTests and `32` JUnit tests passing).

*This mod was created with AI.*
