# Kitty Talents 6.0.1

> **Minecraft Forge 1.20.1** · Bugfix release for 6.0.0. Update the server and every client together.

## 🐛 Fixes
- **Server crash with long names:** a Captain Focus-Fire or boss-finisher cutscene could crash the server when a cat and a name-tagged mob had long names (the subtitle went over the 96-character network limit). Long titles and subtitles are now shortened with "...".
- **Ridden and Twined cats are full speed again:** the 6.0 speed cap lowered the cat's base speed itself, so riding or Twining a fast cat (for example max Feline Agility with the Mobility role) was up to about 38% slower. Base speed is uncapped again. AI movement is still calmed, now with a smooth curve instead of a hard cap, so retreats, fetches and Speed potions are still faster than walking.
- **Targeting behind walls:** a mob the cat had given up on behind a wall could hide every other target for 6 seconds, including mobs attacking the cat or its owner. Given-up mobs are now skipped and the next-best target is chosen.
- **Gun cats keep visible targets:** cats with slow guns (bolt-action, shotguns) no longer drop a target they can see after a few short line-of-sight breaks. They also no longer re-run a full pathfind every AI tick when a hidden target can't be reached.
- **Nine Lives cutscene now plays** when Nine Lives actually revives a cat. The "saved your life!" cutscene now fires for the Healer Guardian revive and credits the Healer that saved you, not a random nearby cat.
- **Reload sound cues are audible** when Sound Cues are turned on.
- **Gun recoil is back** when Cat Animations is on without GeckoLib installed.
- **"Default OFF" is now true:** with Cat Animations off (the default), installing GeckoLib no longer replaces the pounce, dodge, cast and groom animations, and reloads use the classic gun roll with no extra particles.
- **Captain Focus-Fire** only marks hostile mobs while rallying (no more glowing chickens and rabbits), never marks players, and no longer sends idle, retreating or Twined squad cats at targets sealed behind walls.

*This mod was created with AI.*
