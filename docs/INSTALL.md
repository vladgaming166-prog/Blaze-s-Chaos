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
  itemsadder/        # copy into plugins/ItemsAdder/contents/ (see itemsadder README)
```

## Commands

`/bc`, `/bchaos`, `/blazechaos`

Useful extras: `/bc menu`, `/bc stats`, `/bc cosmetics`, `/bc build`, `/bc admin`, `/bc eventsdifficulty <easy|normal|hard|hardcore|extreme|impossible>`.
