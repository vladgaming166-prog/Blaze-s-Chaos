# Blaze's Chaos — Installation

Paper / Purpur **1.21.4**, Java **21**.

1. Stop the server.
2. Copy `target/BlazesChaos-1.0.0.jar` into `plugins/`.
3. Start once so `plugins/BlazesChaos/` is generated.
4. Set `/bc setlobby`, create arenas with `/bc setup`, then `/bc enablemultimodesforsinglemap` if you want Solo/Teams/Mega/Survival on one map.

Soft depends (optional): PlaceholderAPI, Vault, Citizens, ItemsAdder.

## Data folder

```
plugins/BlazesChaos/
  config.yml
  messages.yml
  events.yml
  difficulties/
  events/
  InterfaceGUIs/     # vanilla GUI YAML — reload with /bc reload
  maps/              # Build Your Own Map saves
  playerdata/        # reserved
  database/          # reserved (SQLite file is stats.db at the plugin root)
  logs/
  itemsadder/        # copy into plugins/ItemsAdder/contents/ (or use BlazesChaos-ItemsAdder-Pack.zip)
```

## Commands

`/bc`, `/bchaos`, `/blazechaos`

Useful extras: `/bc menu`, `/bc stats`, `/bc cosmetics`, `/bc build`, `/bc admin`, `/bc eventsdifficulty <easy|normal|hard|hardcore|extreme|impossible>`, `/bc matchtime 15|20`.

Matches last **20 minutes** by default (`/bc matchtime 15` for 15). Solo Survival uses extra lives so a full run is completable. Lethal chaos is gated until later phases; deathmatch starts in the last 3 minutes.

## ItemsAdder Chaos Shard pack

The plugin copies `blazeschaos:chaos_shard` into `plugins/ItemsAdder/contents/blazeschaos/` on startup.

Manual ZIP: extract `BlazesChaos-ItemsAdder-Pack.zip` into `plugins/ItemsAdder/contents/` so you have:

- `plugins/ItemsAdder/contents/blazeschaos/configs/chaos_shard.yml`
- `plugins/ItemsAdder/contents/blazeschaos/textures/item/chaos_shard.png`

Then restart once (or `/iareload` + `/iazip`). Confirm with `/iaget blazeschaos:chaos_shard`.
