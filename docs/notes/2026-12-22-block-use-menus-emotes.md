# 2026-12-22 · Block use, menus and emotes on 26.3-fabric

Written by Claude for whoever works on this branch next. The code was written on 20 December; it was reviewed, tested and
committed on 22 December.

## What changed
- **Blocks respond to use with an empty hand.** 26.x splits block use into `useItemOn` and `useWithoutItem`. Opening
  menus, washing cats, linking beds and taking output moved to `useWithoutItem`; `useItemOn` hands over with
  `TRY_WITH_EMPTY_HAND`. Side effect: the mill, incubator and feeding station now also give their items to a player
  holding something they don't accept.
- **Menus no longer crash the client** when the cat or block isn't loaded there: they fall back to an empty inventory. The
  Kitty Pack menu gets its row count from the server.
- **Hoppers and pipes work (Fabric only).** Bowl, Habitat, oven, workstation, mill, incubator and feeding station expose
  their inventory as a vanilla `WorldlyContainer` (`platform/items/ItemHandlerWorldlyContainer`) with per-side rules.
  Vanilla drops the contents of such blocks itself, on top of our own drop code; `testBrokenContainersDropContentsOnce`
  proves each item drops once.
- `SlotItemHandler.getMaxStackSize` no longer empties and refills the slot to measure it.
- **Emotes and clips move the whole cat** (`GeckoLibReloadBridge.applyEntityPose`), so armour and gear follow the body.
- `/ktemote` and the settings command open their screen a tick later, after the chat screen has closed.
- Bandana, Kitsune Mask and Tactical Visor have item models that 26.x can load. The Producer Stick is in the creative tab.
- Tooltips are drawn once instead of twice; Statistics reset and Dire messages are sent once, by the server.

## Tests
JDK 25, `./gradlew build runGameTestServer`: all 248 GameTests passed. (Forge cannot use `--offline`: ForgeGradle
downloads Mojang's version list on every build.)

## Not checked
The emote poses, screens and item models have not been looked at in a running client.
