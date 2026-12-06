# Kitty Talents 5.2.0

> **Minecraft Forge 1.20.1** · Guns in the mouth, glowing Captains, Advanced Netherite cat armor and a helmet fix. All of it is client-side looks: no world or save changes. Update the server and every client together, as always.

## ✨ New
- **Cats carry TaCZ guns in their mouths.** The gun used to ride a turret harness on the cat's back. Now the cat holds it by the grip, barrel pointing wherever it looks, so it follows the head when the cat aims, turns or sits. It still kicks back when it fires and tips sideways while reloading. A tool equipped alongside a gun is holstered on the back, like it is with a sword.
- **Captains glow in their tier's colour** instead of wearing a crown: the Glowing outline, white for a Standard cat through orange for Copper, blue for Diamond and purple for Netherite. Everyone sees it, through walls too, like the Glowing effect. A Captain that turns invisible stops glowing.
- **Advanced Netherite armor has its own cat textures.** Netherite-Iron, -Gold, -Emerald and -Diamond armor used to look like plain netherite on a cat. Each now shows its gem on the plates: studs, trim bands and seams in silver, gold, emerald green or diamond blue. (Kitty Talents' own art, made from its netherite cat armor.)

## 🐛 Fixes
- **Helmet chin straps join the helmet.** The strap was painted only under the chin, and the helmet's sides stop a pixel above the jaw, so the strap floated below the face. It now runs down the front of both cheeks to meet it, on every helmet.
- **The gun's recoil kick shows.** It compared the server's tick count with the client's, so it almost never played.

## 📏 Rules (unchanged, now tested)
- **One Captain of your own at a time.** Captains whose owners trust you don't count toward it, however many there are: if two other players each trust you on their Captain, you have your own plus those two. Making another of your cats Captain replaces only your own. Only a cat's owner can make it Captain.

## 🔧 Under the hood
- `TreatBakingRecipe` and `HabitatProductionRecipe` mark `isSpecial()` so the client no longer logs an unknown recipe-book category warning on join.
- `TalentedCatGunHarnessLayer` is now `TalentedCatGunLayer` (mouth anchor); `TalentedCatArmorLayer.textureName` picks textures by armor material name; `TalentedCat#ticksSinceShot`.
- `tools/asset_gen/armor_textures_52.py` adds the chin straps and makes the four Advanced Netherite textures (repeatable).
- Dev runs: `gradlew runRenderMatrix -PrenderMods` loads TacZ and any jars in `run-render/devmods` (not committed), so the render matrix shows guns (rifle, pistol, LMG, sniper rifle) and modded armor. Dev runs now remap other mods' mixin refmaps (the Forge MDK setting), which is what made TacZ and Curios crash in dev.
- New GameTest `testTrustedCaptainsDontCountTowardYourOwn` (219 in all) and unit tests for the armor textures and chin straps.
- The handbook's TacZ pages, the guide and the CurseForge description describe the gun in the mouth and the Captain's glow.

*This mod was created with AI.*
