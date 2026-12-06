# Kitty Talents 5.1.1

> **Minecraft Forge 1.20.1** · Everything since 5.0.1: the 5.0.2 hotfix, 5.1.0 and 5.1.1. Update the server and every client together.

## 5.1.1: bug fixes and a Habitat energy bar

### ✨ New
- **Energy bar in the Habitat screen**, under the outputs. Hover it for the stored FE (up to 20,000). The bar lights up while the Habitat has the 40 FE per tick it needs for double speed.

### 🐛 Fixes
- **Morning gifts can't be farmed any more.** Cats gave gifts every time you got out of bed, so sleeping and clicking "Leave Bed" partway through the night gave gifts without limit. Gifts now come only when the night actually passes, once a morning. (Reported by a player.)
- **Support cats come through portals with you.** Followers changing dimension with their owner were picked from a fixed list of modes, so Support cats (and follow modes from add-ons) were left behind, while Guard and Aggressive cats got pulled off their posts. Now every mode that follows you comes along, and only those.
- **The whistle's Return Home goes to the right dimension.** It teleported the cat to its bed's coordinates in whatever dimension the cat was in, so a cat in the Nether with a bed in the Overworld could land in lava. It now crosses to the bed's dimension. Cats also no longer try to walk to a bed in another dimension.
- **Co-owner items follow the trust roles.** Thirteen items only checked "is this a co-owner", so a Rider could use them all:
  - **Handler and up:** the Kitty Whistle, Cat Laser Pointer and Base Pin.
  - **Full co-owners and up:** collars, the Gender Ribbon, Grooming Shears, the Kitty Work Clipboard, the Pet Carrier, Breeding Catnip, Spirit Catnip and the tier-upgrade treats.
  - **Owner only:** the Catnip Respec Elixir and the Catnip Amnesia Treat.
  - Food, healing, toys and trackers still work for every co-owner.
- **Happy Eater's meat rule works.** The cat food tag also held every meat, so every cat ate beef and pork from bowls and Habitats. Now beef, pork, mutton and rabbit need Happy Eater. Every cat eats fish and chicken, by hand too.
- **Habitat recipes give all their outputs.** Only a recipe's first output was ever made, so the bonus outputs and chances JEI shows never dropped (for example the catnip recipe's 50% Catnip Treat). Each extra output now rolls by its chance every cycle, through the Smelter Upgrade too. A Nekomata's double cycle rolls them twice.
- **The catnip Habitat recipe runs at its own speed.** It wrote its time as `ticks`, which nothing read, so it used the 160-tick default instead of its 200. Habitat recipes accept `ticks` or `duration` now.

## 5.1.0: Smelter Upgrade and Habitat supply fixes

### ✨ New
- **Smelter Upgrade.** A new Kitty Habitat upgrade: put it in an upgrade slot and the raw ores your worker cat produces come out as ingots, as if they went through a furnace (raw iron becomes iron ingots, raw gold becomes gold ingots). It works with every ore a furnace can smelt, modded ores included, and needs no fuel. Diamonds, coal and other products stay as they are. One per Habitat is enough. Recipe: a Productivity Upgrade (Tier I - Basic) in the middle, furnaces on the four sides, iron ingots in the corners. (Suggested by a player.)

### 🐛 Fixes
- **Habitat supplies now feed the worker.** The food slot feeds the worker whenever a whole meal fits (or it is below 50 hunger), whether the cat is housed inside or linked from outside. Before, only a housed cat ate from it, and only below 50 hunger, so food could sit in the slot for hours, and a linked worker could starve next to a full food slot. (Reported by a player.)
- **The catalyst slot only takes catalysts** (the Resource Catalyst, the Super Catnip Catalyst, and whatever a Habitat recipe uses). It used to take anything, so shift-clicked items could end up in it and do nothing.
- Hovering an empty upgrade, food or catalyst slot now says what goes in it.

## 5.0.2: recipe hotfix

### 🐛 Fixes
- **Ball of Yarn** no longer clashes with vanilla White Wool (both were 4 string in a square, so one of them could not be crafted). New recipe: 4 string around any wool, in a plus, makes **2** Balls of Yarn.
- **Comfy Cat Bed** no longer clashes with the vanilla bed (both were 3 wool over 3 planks). New recipe: wool, string, wool over 3 planks.

*This mod was created with AI.*
