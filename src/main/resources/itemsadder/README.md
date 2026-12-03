# ItemsAdder — Chaos Shard only

Blaze's Chaos uses ItemsAdder **only** for the custom Chaos Shard item texture.

GUIs are vanilla chest inventories. Do **not** install ItemsAdder GUI layouts or icon packs for this plugin.

## Install

1. Copy `BlazesChaos/` from this folder into:
   `plugins/ItemsAdder/contents/BlazesChaos/`
2. Put **your** shard PNG at:
   `plugins/ItemsAdder/contents/BlazesChaos/resourcepack/blazeschaos/textures/item/chaos_shard.png`
3. In-game: `/iazip` (or restart + regenerate the ItemsAdder pack).
4. Confirm `config.yml`:

```yaml
solo-survival:
  shard-item:
    itemsadder-id: "blazeschaos:chaos_shard"
```

If ItemsAdder is missing, the plugin falls back to a vanilla `AMETHYST_SHARD`. It will not crash.

The plugin does **not** ship a final shard texture. You provide that PNG separately.
