# Implementation report — existing plugin upgrade

This is an in-place upgrade of Blaze's Chaos. No second plugin.

## Delivered

1. **Global events** — `ArenaBounds` from WorldBorder, `BlockBatcher` (main-thread, default 800/tick), `TemporaryBlockStore` restore after waves. Water/lava floods no longer leave edge safe-zones.
2. **Difficulty** — EASY / NORMAL / HARD / HARDCORE / EXTREME / IMPOSSIBLE YAML files, progressive scaling, combined-chaos chance, warning scaling.
3. **Anvils** — successful anvil hits eliminate through `onPlayerDamage` (armor ignored). Falling anvils cleaned up.
4. **Event library** — new events registered (rising void, block decay, gravity chaos, toxic rain, explosive blocks, extreme wind, frozen arena, disappearing platforms, double chaos, random effects, lava-flood, water-flood, anvil-rain) plus combined chaos incompatibility lists.
5. **Vanilla InterfaceGUIs** — YAML chest GUIs in `InterfaceGUIs/`, player-head textures, no ItemsAdder GUI icons.
6. **Build Your Own Map** — isolated plots in `blaze_build`, save/rename/delete/validate/publish, undo/redo, usable as custom arenas.
7. **ItemsAdder** — Chaos Shard contents pack ZIP: `BlazesChaos-ItemsAdder-Pack.zip`. Identifier `blazeschaos:chaos_shard`. Uses the provided shard PNG. No GUI textures.
8. **Gameplay / stats / cosmetics / scoreboard / admin** — XP/levels/losses/survival records (SQLite `player_progress`), victory/elim particles, scoreboard difficulty lines, `/bc admin` panel.

## Your assets still required

- Optional: host the ItemsAdder resource pack (`/iazip`) after extracting `BlazesChaos-ItemsAdder-Pack.zip`.
- Optional custom player-head texture values in `InterfaceGUIs/*.yml` (`head-texture`).

## Compatibility

Paper/Purpur 1.21.4, Java 21, existing commands `/bc` `/bchaos` `/blazechaos`, existing game modes preserved. `HARDCORE` difficulty kept.
