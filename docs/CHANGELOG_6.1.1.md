> **Minecraft Forge 1.20.1 · Forge 26.3 · Fabric 26.3** · Bug-fix release. The 26.3 builds of 6.1.0 had port bugs (several in the Producer Stick and combat) and have been withdrawn; use these. On 26.3 the full GameTest suite now runs on both loaders and passes 245/245. Update the server and every client together.

## 🐛 Fixes (all versions)
- **Abilities in a new world:** an ability a cat had never used could not be cast until the world was older than its cooldown (ultimates: the first ~25 seconds), while the Twine HUD showed it ready. A never-cast ability is now ready.
- **`/kittytalents audit`** no longer fails its Cat Mode check (it still expected 20+ modes; there are 12 since the 4.0 rework).

## 🐛 Fixes (Forge 26.3 and Fabric 26.3)
- **Producer Stick:** the Conduct list offered **Rebuild for cats that were still loaded**; now only for missing cats, as on 1.20.1. Opening the list no longer serialises every loaded cat in every dimension (it refreshes cats near you, as on 1.20.1).
- **Twine dodge** gave 15 ticks of full invulnerability instead of the normal hit cooldown.
- **Nekomata Dual Strike**'s second hit was blocked by the hit cooldown (also Apotheosis armor pierce and TaCZ shots).
- **Kittens** all had the same small hitbox; it grows with the growth stage again.
- **Habitat** extra outputs (e.g. Catnip Treats) roll twice on a Nekomata's double cycle again.

## 🐛 Fixes (Fabric 26.3 only)
- **Morning gifts** came on any wake-up (leaving the bed, being woken early); only a night that actually passed gives gifts again (the 5.1.1 fix).
- **A stale copy of a rebuilt cat** could be released from a Carrier or Habitat or summoned; it is refused, as on Forge.
- **Smelter Upgrade** stacked to 16; it is 1, as on Forge.
- Cats saved by a Forge build keep their extra data (cooldowns, flags) when loaded on Fabric.

## 🔧 Under the hood
- The GameTest suite is ported to 26.3 (data-driven tests) on Forge (`./gradlew runGameTestServer`) and Fabric (same task), and every run starts from a fresh world. 1.20.1: `247/247`; 26.3: `245/245` on each loader (the TaCZ Warden arena tests stay out until TaCZ has a 26.3 build).
- Details for developers: `docs/notes/2026-12-20-gametests-26.3*.md` on the 26.3 branches.

*This mod was created with AI.*
