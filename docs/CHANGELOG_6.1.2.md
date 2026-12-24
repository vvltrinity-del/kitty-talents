# Kitty Talents 6.1.2

Minecraft 1.21.1 (NeoForge) is the main version from 6.1.2 on, next to Forge 26.3 and Fabric 26.3. The last 1.20.1 release
is 6.1.1.

## Modded armor looks like cat armor
6.1.0 drew modded armor (and resource-pack retextures) from the armor's own texture by squeezing each face of the
player model's texture onto the matching cat face. The cat faces are much smaller and shaped differently, so most
modded sets came out as smeared stripes covering the whole cat. The generated texture is now the hand-made iron cat
armor, recoloured with that armor's main colour (plates, seams and highlights) and its accent colour (the studs).
Dyeable modded armor stays grey and takes its dye. Generated textures are rebuilt on a resource reload (F3+T).
- Fixed after the first in-game test: near-white armor (Aether Valkyrie) came out bright blue, and the template's dark straps
  became black bands across the cat's back and helmet. Shading now scales the armor's own colour (never below 45%), the
  base colour ignores near-white highlights and near-black outlines, and a colourful trim (gold, a gem) wins as the accent.
- `CatArmorRecolor` (palette + recolour, unit tested) replaces `CatArmorUvRemap`; `CatArmorTextures` finds the item's
  texture and caches results.
- Render matrix: `gradlew runRenderMatrix -PrenderMods` loads Deeper and Darker and Advanced Netherite for
  `18_armor_modded_warden` / `_resonarium` and `18_armor_netherite_*`.
- Armor that colours itself, and optional resource packs that come inside a mod, now show on cats too.

## Neko Night buffs end at sunrise
Monsters that spawned during a Neko Night kept Strength, Speed and Resistance for up to 10 minutes after sunrise. The buffs
now come off at sunrise, and a monster that was unloaded then loses them when it next loads. Effects a monster got from
anything else stay.
