# Kitty Talents 6.1.2 (Fabric 26.3)

## Modded armor looks like cat armor
Modded armor and resource-pack retextures used to be squeezed from the player model's texture onto the cat, which came out as
smeared stripes. They are now the hand-made iron cat armor, recoloured with the set's main colour (plates, seams and
highlights) and its accent colour (the studs). Dyeable armor stays grey and takes its dye. Vanilla copper armor, which has no
hand-made cat texture, gets its own colour this way too.
- Fixed on Fabric: armor retextured by a resource pack never showed on cats. Fabric names a mod's own files after the mod, and
  the check took them for a resource pack.
- `CatArmorRecolor` (palette + recolour, unit tested, same file as on 1.21.1) replaces `CatArmorUvRemap`.

## Neko Night buffs end at sunrise
Monsters that spawned during a Neko Night kept Strength, Speed and Resistance for up to 10 minutes after sunrise. The buffs
now come off at sunrise, and a monster that was unloaded then loses them when it next loads. Effects a monster got from
anything else stay.

## Blocks, menus and emotes
- Blocks respond to use with an empty hand again (opening menus, washing cats, linking beds, taking output).
- Menus no longer crash the client when their cat or block is not loaded there.
- Emotes and clips move the whole cat, armor and gear included.
- The Combat Bandana, Kitsune Mask and Tactical Visor have item models, and the Producer Stick is in the creative tab.
- Tooltips are drawn once instead of twice.
