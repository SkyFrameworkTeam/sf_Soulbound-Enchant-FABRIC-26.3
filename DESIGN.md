# Design — Soulbound

This file only contains what is recorded in the code and in my project notes. Sections marked TODO are for me to write.

## Why this mod exists (the problem it solves on my server)

TODO(Javi): explain what was missing on your server and why you wanted it.

## Key design decisions

- Treasure fishing uses `#minecraft:on_random_loot`, so no Global Loot Modifier is needed.
- Deliberately NOT in `#non_treasure`, so mobs never spawn with Soulbound gear.
- Flow (NeoForge): `LivingDeathEvent` LOWEST (remember slots by stack identity) -> `LivingDropsEvent` HIGHEST (remove from drops, store in persistent NBT) -> `Clone` (give back).
- Waystones integration uses the id `waystones:warp_stone` (checked against the 21.1.46 jar).
- Fabric: same tag fix as BetterMining (enchantment tags added by hand, 2026-10-27).

## Permissions

No commands. TODO(Javi): describe any other permission rules (owner checks, claims, config).

## Naming and versioning

- Naming: every SkyFramework mod starts with `sf_` (project folder, mod id and jar name). Rule set on 2026-10-28.
  This mod keeps its older id `soulbound-gametest`: changing the id of a released mod breaks existing worlds (items and registries).
- Versioning: `mod_version` in `gradle.properties`.
- Jar names follow `sf_<id>-<loader>-<minecraft>-<version>.jar` in the newer mods.

## More detailed notes

- [README.md](README.md)
