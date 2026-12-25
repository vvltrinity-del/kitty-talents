# Kitty Talents 6.1.3

A bug-fix version, with the things the first phone playtest asked for.

## New
- **Kittens take time.** After two cats breed, the mother has the kitten about 5 minutes later. The Home tab and Jade count
  down. The Kitten Incubator also needs about 5 minutes. Config: `kittenSeconds` (0 = at once) and `incubatorSeconds`.
- **Ammo pouch:** with TaCZ, a cat's pouch opens from the Gear tab and the Home tab. The Kitty Pack
  button moved from the Home tab to the Gear tab.
- **Touchscreens:** a small paw button in the inventory opens tap buttons for everything that needs a key: Whistle, Emotes,
  Twine, and while Twined the abilities, Ultimate, Reload, Dodge, Team synergy and Untwine. It can be turned off in
  the mod's settings. Lists scroll by dragging, and the Talents list and the Whistle have ▲▼ buttons.
- **Twine animation:** you turn into light and stream into your cat, and burst out of it in a puff when you untwine, while
  the camera glides along. Other players see it too. Turn it off with the "Twine" button in the mod's settings
  (`twineAnimation`).
- **Untwining** puts you beside the cat, looking the way it looked. If there is no room there, you wake up where your body rested.

## Fixed
- **Twine:** the item in your hand no longer covers the cat's view.
- **Twine:** the cat on your screen and the cat on the server could drift apart (lag, a bump, Arcane Blink or Shadow
  Strike) and nothing put that right, until only sky was drawn. Your screen now follows the server. The body follows the cat
  sooner, is never put inside a wall, and what it rests in no longer covers the view. It uses nothing while it sleeps, view effects
  end with the session, and the HUD shows the real cooldowns.
- **Twine front view:** with F5 twice you see the cat's face.
- **Combat tab:** changing a slot skips skills that another slot uses.
- **Treat Oven:** JEI lists its own recipes.
- **Kitten Incubator:** takes only cat food and catnip.
- **Neko Night** lasts until morning, also when it was started by day, and is forgotten when the world closes.
- **Fabric:** Team synergy is on N by default (X did nothing: vanilla uses it; change it in Controls if you played before).
  Storages without fixed slots take new items, grass inside a claim no longer drops catnip, and the mod only loads on the
  Minecraft version it was made for.
- **Jobs:** ripe crops only, workers deliver when idle, Couriers and Sorters skip full chests, Station upgrades work, and
  the Gunsmith crafts.
- **Habitat:** upgrades count once per slot, housed cats use their talents, FE use follows `habitatFePerTick`.
- **Combat:** ability damage is no claw hit, Neko Night bonuses count once, status kills give credit, Apotheosis effects
  apply once.
- **Behaviour:** cats skip bowls, items and torch spots they can't reach, a downed cat recovers on its own bed, carried and
  called cats hold their new place, and cats told to sit stay seated after loading.
- **Guns:** ammo is counted right, and an empty gun is never hidden in a pack the owner can't open.
- **Water:** a cat you ride or Twine with floats and swims instead of sinking. While Twined, Space swims up and Sneak dives.
- **Dire Treats** and the other treats stop at the level cap (100, or whatever your config allows). A refused treat isn't used up.
- **Twine camera:** the view no longer swings up and down by itself while the cat walks.
- **Sitting:** a cat told to sit stays seated when you call it, also from another dimension. It no longer walks around in the
  sitting pose, a right-click on a standing cat always sits it down, and the Home tab's button says Stand when it sits.
- Many smaller fixes: hoppers, item loss, co-owner rules, the Whistle, the Clipboard and the Base Pin.

## Config
`armoryRankForGuns` (default 1) replaces `requireArmoryRankForGuns`, which did nothing. `workerChunkLoading` is gone.
