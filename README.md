# Kitty Talents 6.1 (Minecraft 1.21.1, Fabric)

> Other versions: [NeoForge 1.21.1](https://github.com/vvltrinity-del/kitty-talents/tree/main) (the main one),
> [Forge 1.20.1](https://github.com/vvltrinity-del/kitty-talents/tree/mc-1.20.1),
> [NeoForge 26.3](https://github.com/vvltrinity-del/kitty-talents/tree/mc-26.3-neoforge) and
> [Fabric 26.3](https://github.com/vvltrinity-del/kitty-talents/tree/mc-26.3-fabric). How this port works:
> [docs/notes/2026-12-24-port-1.21.1-fabric.md](docs/notes/2026-12-24-port-1.21.1-fabric.md).

Kitty Talents turns cats into trainable companions. They level up, learn talents, wear gear, fight with their own
moves, work jobs, breed into stronger production tiers, and you can take direct control of one with **Twine**.
Kittens grow up, every cat has a personality, and the bond between you and a cat grows as you spend time together.

## Getting started

1. **Tame** a wild Talented Cat with a **Catnip Treat** (always works), Catnip (1 in 2) or raw fish (1 in 3).
   A newly tamed cat starts with enough skill points to max out any one regular talent.
2. Right-click your cat with a **Stick** or the **Laser Pointer** to open its screen.
3. Right-click with an empty hand to make it sit or stand. Sneak + empty hand to pet it.

## The cat screen

Seven tabs, in a wood-and-leather style. Switch tabs with the mouse, **Ctrl+Tab** or the keys **1-7**.

| Tab | What it does |
|---|---|
| **Home** | Portrait with level, HP, XP, Energy and the bond bar. Personality, behaviour mode and job, Sit, Kitty Pack, ammo pouch (TaCZ), Whistle, TWINE. Rename and co-owners. |
| **Talents** | Every talent with rank pips, its description, its mastery perk and the TRAIN button. Respec. |
| **Gear** | Weapon, accessory, tool, four armor pieces, three cosmetics, with your inventory underneath. Drag items in and out, or shift-click to move one. Opens the Kitty Pack and the ammo pouch. |
| **Style** | Collar colour, skin (built-in and from packs), and the breeding codex. |
| **Stats** | Lifetime records: kills, damage, distance, food, blocks mined and more. Sneak + right-click with Coal to wipe them. |
| **Combat** | Role, element, the four Twine ability slots and loadout presets. |
| **Twine** | Start Twining, plus the controls and what the cat's body can do. |

Co-owners see the same screen without the owner-only controls (training, respec, renaming, managing co-owners).

## Progression

- **XP and levels:** cats earn XP from kills and level up to the configured cap (default 100), gaining skill points.
  Treats also level a cat directly.
- **51 talents** in combat, utility, mobility and support. A rank costs more points the higher it goes.
  Four talents (Nine Lives, Mouser, Fisher Cat, Pillow Cat) start at rank 1 for free.
- **Mastery:** maxing a talent unlocks a mastery perk. For example, maxed Feline Armor repairs the cat's armor like
  Mending, and maxed Alchemy Kitty moves your debuffs onto the enemy your cat hits.
- **Dire talents** (Sky Feline flight, Mole Cat mining, Frenzy Focus, Alchemy Kitty, Catnip Catastrophe) need one
  **Dire Treat** (Master Catnip Treat + Ghast Tear + Diamond) at the required level.
- **Respec** with a Catnip Respec Elixir refunds every paid rank.
- **12 combat roles**, **9 elements**, **22 abilities** (including 8 ultimates), and **role promotions** at max level for a signature perk.

## Behaviour modes

Docile, Stay, Follow, Wander, Guard, Hunting, Aggressive, Tactical, Support, Fetch, Work and Return Home.
Each mode decides whether the cat follows you, holds a spot, and what it is allowed to attack. Every cat **stalks and
pounces** as its opening move, dodges arrows and creeper blasts, and retreats when badly hurt (except in Aggressive).
The **Kitty Whistle** commands all your cats nearby at once (including **Guard Base**). Switch it between "mine only" and "mine + co-owned",
and right-click a command to pin it to the favourites row. The **Base Pin** marks base areas, assigns guard posts,
and lets Guard cats patrol in pairs of 2 around your base and nearby Cat Trees (with Captains taking Cat Tree priority).
The **Producer Stick** conducts cats across dimensions (To Self and To Bed) and can **Rebuild** a cat with zero data loss
from its Cat Directory snapshot if its dimension is missing or it cannot be found.

## Jobs and production

- **Jobs** (Work mode): Farmer, Lumberjack, Miner, Rancher, Courier, Sorter, Fisher, Collector and Gunsmith (TaCZ).
  A job only runs while the cat is clocked in.
- **Production tiers:** Standard, Coal, Copper, Iron, Gold, Lapis, Redstone, Emerald, Diamond and Netherite. Breeding two
  cats of the same tier gives the next tier. Higher tiers are tougher and hit harder.
- **Kitty Habitat:** house a cat and it produces its tier's resource over time. That uses up food from
  its supplies: one food makes 10 products for a Standard cat, one less with every tier, 1 for Netherite. Add catalysts, Productivity Upgrades,
  or the **Smelter Upgrade** (auto-smelts raw ores into ingots), and supply 40 FE/t (shown on the Habitat energy bar)
  for double speed. Personality and bond affect output.
- **Kittens take time:** about five minutes, bred or from the Kitten Incubator (`kittenSeconds`, `incubatorSeconds` in the config).
- **Touchscreens:** on phones (Android launchers such as Mojo Launcher), the paw button in the inventory opens a small panel of tap buttons for everything that needs a key. You can keep moving while it is open.
- **Nekomata:** feed Spirit Catnip to a parent before breeding for a guaranteed two-tailed Nekomata kitten with circling spirit fire.

## Living cats

- **Growing up:** kittens go through Newborn, Kitten and Junior before they are adults. Young cats are smaller and
  can't be ridden yet. Feeding speeds growth up.
- **Personality:** each cat has one trait with a bonus and a quirk: Brave, Lazy, Curious, Playful, Shy or Greedy.
  Kittens usually inherit a parent's trait.
- **Bond:** time together, petting, feeding, play and fighting side by side raise the bond (levels 1 to 10).
  Perks unlock at levels 2, 3, 5, 7 and 10, from Regeneration when you pet the cat to bonus damage near you.
- **Mood:** hunger, sleep and bond make a cat Happy, Content or Sulky (shown on its Home tab). A happy cat hits 10% harder; a
  sulky one 15% softer, and it turns its back on you for a while. After two weeks without care the bond slowly drops, never
  while you are offline. After two weeks apart, your cat jumps up on you.
- **Petting** (sneak + empty hand) heals 5% of its health, at least a heart, once a second.
- **Loot:** a cat with Paw Retriever grabs what you and your cats kill while you fight; mastered, everything a mob dropped at
  once. Things you already carry go to you, the rest into its pack.
- **Carry a cat on your head** with K, and use the Tracker (J), Locator Orb (O), Treat Bag (Y) and Work Clipboard (I) from
  a worn slot or your inventory.
- **Two seats:** Feline Steed at rank 5 takes a second rider.
- **Cat Field Guide:** new players get one with a few treats (game rule `kittyTalentsStarterKit`), or craft it from a book and a Catnip Treat.
- **Phones:** the paw menu (paw button in the inventory, on by itself in Android launchers) has buttons for every key and its own
  movement pad.
- **Cat Tree:** a two-block perch. Guard and Wander cats rest on it and mark nearby monsters with Glowing.
- **Captain:** at bond level 10, promote one cat to Captain (★ on its Home tab; glows in its tier's colour). In Guard or
  Wander it makes monsters glow, and from a Cat Tree or patrol it rallies nearby cats (+10% damage) and Habitats (+5% speed).
  When a Captain engages bosses or elites (`40+` max HP), it triggers **Focus-Fire** (marking the target, rallying nearby squad cats within 24 blocks, and granting +20% synchronized combo damage for 10s).
- **Squad Emotes & 3D Accessories:** Press **H** (or `/ktemote <salute|flip|roll|crouch>`) to command nearby cats to perform synced squad emotes together. Craft and equip 3D cosmetics including the **Tactical Cyber Visor**, **Shrine Kitsune Mask**, and **Tactical Combat Bandana**.

## Cinematics & GeckoLib 4 Animations (Opt-In, Live Toggle)

Built directly into Kitty Talents 6.0 — **all cinematic toggles default to OFF** and switch live in-game with zero restart via **Mods → Kitty Talents → Config** or `/ktcinematics`:

- **GeckoLib 4 Skeletal Animations (Optional):** 13 full keyframed limb animations on a 12-bone rig — 3-phase TaCZ gun reloading with an animated 3D magazine, claw lunges, pounces, gun recoil, petting biscuits, grooming, dodges, ability casting, ascension hover, and all 4 squad emotes (falls back cleanly to bone-only animation if GeckoLib 4 is not installed).
- **Anime Cutscenes & Impact Frames:** Element-themed Ultimate cutscenes (all 8 Ultimates), Captain Focus-Fire rallies, Dire Awakening, Nine Lives clutch saves, Boss Finishers, and tuned high-contrast Impact Frames with configurable spacing (`26` ticks default).

## Care

Cats get hungry. Feed them fish by hand, or fill a **Cat Food Bowl** and they eat by themselves. They sleep on
**Cat Beds** at night and use scratchers. A cat that drops to 0 HP is **downed**, not dead. Revive it with a Golden Apple,
Milk or Warm Milk. Nine Lives can bring it back on its own, with a cooldown.

## Twine

Press **TWINE** to control your cat directly while your body sleeps safely where you left it. You move, jump, claw,
pounce and dodge as the cat, and use its four ability slots (V, G, B and R for the ultimate). Press **U** to return.
A HUD shows HP, Energy, the ultimate meter, cooldowns and status effects. Your body is always restored if the cat dies,
you die, log out, change dimension or the game crashes.

## HUD

When you're not Twining, small cards show your nearby cats that are following you, hurt or downed. Turn them off or
change how many show in `config/kittytalents-client.toml`.

## Co-owners

Add another online player as a co-owner from the Home tab, then click their chip to set a role:

- **Rider:** may ride the cat.
- **Handler:** also commands it (modes, whistle, jobs) and Twines.
- **Full:** also changes gear and style.

Only the owner can train, respec, rename or manage co-owners. A co-owner can leave on their own. Cats that aren't
yours show their owner's name on the HUD, and other players see a label over a Twined cat and its resting body.

## Packs and addons

- **Skins** come from datapacks plus a resource pack for the texture (`docs/examples/sunset_skin_pack`).
- **Balance** is tunable from a datapack: talent, ability, trait, growth and bond numbers
  (`/kittytalents tuning export` writes every default).
- **Addons** can add talents, abilities, modes, jobs and AI goals through the API (`docs/EXTENDING.md`).

## Mod compatibility

Built-in: **GeckoLib 4** (optional 13-clip skeletal cat animations + 3D reloading magazine), **TaCZ** (cats carry guns in their mouths, ammo pouch, Gunsmith job), **Apotheosis**, **Curios**, **Jade**,
**Farmer's Delight** foods, and **JEI** (Habitat outputs and breeding outcomes). Advanced Netherite cat armor also has its
own gem-trimmed textures. The separate **[Kitty Talents Compat](https://github.com/vvltrinity-del/kitty-talents-compat)** addon adds Apothecats + Apothecat Forge Menu, Puffish's Skills, Relics, Applied/Curios Ammo Box, Sophisticated Storage & Backpacks, Iron's Spells, Ars Nouveau, Immersive Aircraft, Create, Champions, Boss Slayer, Kitty Slippers, Target Dummy, Gateways, Lootr, FTB Teams/Chunks/Quests, Teleport Follow, and Corpse Guard.

## Installing

Build with `./gradlew build` (Gradle runs on JDK 25, the mod is built for Java 21) and put `build/libs/kittytalents-fabric-1.21.1-6.1.4+fabric.jar` in your `mods` folder with
Fabric Loader 0.16.10 or newer and Fabric API for Minecraft 1.21.1. Server and clients must run the same build. Do not open a 1.20.1 world with it.
To safely remove the mod from an existing world, run `/kittytalents uninstall` first (`/kittytalents reinstall` restores them).
