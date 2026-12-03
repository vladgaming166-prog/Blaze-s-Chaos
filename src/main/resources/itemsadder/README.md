# ItemsAdder — Chaos Shard pack

Blaze's Chaos uses ItemsAdder **only** for the Chaos Shard texture.

GUIs are vanilla chest inventories. This pack contains no GUI layouts or GUI icons.

## Identifier

`blazeschaos:chaos_shard`

This must match `solo-survival.shard-item.itemsadder-id` in Blaze's Chaos `config.yml`.

## Download

https://github.com/vladgaming166-prog/Blaze-s-Chaos/raw/cursor/blazes-chaos-plugin-0bd3/BlazesChaos-ItemsAdder-Pack.zip

## Install from ZIP

1. Extract `BlazesChaos-ItemsAdder-Pack.zip` into `plugins/ItemsAdder/contents/`
2. You must end up with:
   `plugins/ItemsAdder/contents/blazeschaos/configs/chaos_shard.yml`
   `plugins/ItemsAdder/contents/blazeschaos/textures/item/chaos_shard.png`
3. In-game (op): `/iazip` then `/iareload` (or restart once)
4. Join with the generated resource pack
5. Confirm: `/iaget blazeschaos:chaos_shard`

If the shard is still vanilla, ItemsAdder had not finished loading items. Update to this plugin build — it refreshes the shard when ItemsAdder fires its load event. Then run `/bc reload`.

If ItemsAdder is missing, Blaze's Chaos falls back to a vanilla `AMETHYST_SHARD` and will not crash.
