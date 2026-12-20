# libs

The build compiles against these mod jars. They aren't in the repository (they belong to their authors), so put them here
yourself, with exactly these file names:

| File | Mod (Minecraft 1.20.1, Forge) |
|---|---|
| `tacz-1.20.1.jar` | Timeless and Classics Zero (TaCZ) |
| `jade-1.20.1.jar` | Jade |
| `curios-1.20.1.jar` | Curios API |
| `jei-1.20.1-forge-15.62.0.217.jar` | Just Enough Items 15.62.0.217 |
| `geckolib-forge-1.20.1-4.8.4.jar` | GeckoLib 4.8.4 |
| `mclib-20.jar` | McLib 20 |

All of them are `compileOnly`; players don't need any of these mods installed. Build with `-PwithCompat` to also load
TaCZ, Jade, Curios and JEI at runtime in the dev client.
