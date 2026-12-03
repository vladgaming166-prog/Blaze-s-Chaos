# Configuration

Existing files stay the source of truth. New folders add detail without replacing them.

## Difficulty (`difficulties/*.yml`)

Each file independently sets frequency, intensity, damage, rise speed, warning multiplier, combined-chaos chance, and `scale-per-minute` (progressive scaling as the match continues).

`IMPOSSIBLE` is the hardest fair profile: short warnings, stacked events, lethal anvils.

## Events (`events.yml` + `events/*.yml`)

Per-event YAML is merged on load into `events.yml` (`enabled`, duration, chance, cooldown, settings).

Environmental floods use the **WorldBorder square**, batched on the main thread, then restored from `TemporaryBlockStore`.

`combined-chaos.incompatible` lists pairs that must not run together.

## InterfaceGUIs

Vanilla chest menus. Any item may be `PLAYER_HEAD` with `head-texture`:

- Mojang texture value (base64 starting with `eyJ`)
- `http://textures.minecraft.net/texture/<hash>`
- texture hash only
- player name (16 chars)

Actions include `OPEN_*`, `JOIN_*`, `SET_DIFFICULTY:HARD`, `COMMAND:bc shop`, build actions, `CLOSE`, `BACK`.

## Build Your Own Map

`config.yml` → `build.*` plot size, gap, block limit, tools, allowed-blocks (empty = all normal blocks).

Saved maps live in `maps/<uuid>/<name>.yml`. Publish creates a normal arena tagged `custom-map`.
