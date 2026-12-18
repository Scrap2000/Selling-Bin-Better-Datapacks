# Effect processor

ID: `selling_bin_better_datapacks:effect_processor`

Reads `minecraft:potion_contents` (including custom effects), `minecraft:suspicious_stew_effects`, and `minecraft:food` effects. Works with registered modded effect IDs stored in these components. Arbitrary mod-specific storage requires the NBT Reader.

```json
{
  "type": "selling_bin_better_datapacks:effect_processor",
  "effect": "minecraft:speed",
  "on_match": "duration_seconds * level * 0.5"
}
```

## Configuration

| Field | Default | Meaning |
|---|---|---|
| `effect` | `"*"` | Effect ID or wildcard for any effect. |
| `min_level` | `1` | Minimum displayed level (amplifier + 1). |
| `max_level` | `2147483647` | Maximum level. |
| `min_duration` | `0` | Minimum stored duration in ticks. |
| `max_duration` | `-1` | Maximum stored duration; -1 is unlimited. |
| `effects` | `[]` | List of requirements; each requires effect ID, other fields have the defaults above. |
| `match_mode` | `all` | all, any, none, exact. |
| `aggregation` | `first` | first, sum, average, min, max. |
| `on_match` | `""` | Pricing expression when requirements match. |
| `on_no_match` | `""` | Pricing expression otherwise. |
| `can_sell` | Absent | Additional numeric/logical condition. |
| `can_sell_on_match` | `true` | Allow matched items. |
| `can_sell_on_no_match` | `true` | Allow unmatched items. |
## Matching and aggregation

`all`: every requirement has a matching entry. `any`: at least one entry matches. `none`: no entry matches. `exact`: every requirement matches and every entry matches at least one requirement (not a one-to-one match).

A nonempty requirements array replaces the single top-level requirement. The expression is evaluated against selected entries; `first`, `sum`, `average`, `min`, and `max` combine expression results before applying the price mode once. Empty/no-match cases use zero-valued per-entry numeric variables and still expose counts. The additional `can_sell` condition must hold for every selected entry when matched, or for the zero-entry context otherwise. Empty pricing expressions leave the price unchanged. Selling checks do not have access to base/current prices.

Also supports [price modes](../Price-Modes.md), [shared variables](../Variables.md), and [descriptions](../Custom-Descriptions.md).


## Duration and probability
20 ticks = 1 second; 1,200 ticks = 1 minute at normal tick rate. Infinite duration is stored as -1 and only matches an unlimited maximum. Use `infinite` to avoid negative price formulas. Stored durations are not necessarily actual applied durations for splash/lingering potions or arrows. Food effects have a probability from 0 to 1; potion and stew effects use 1. No probability filter is provided directly; use expressions or `can_sell`.

For multiple effects:

```json
{
  "type": "selling_bin_better_datapacks:effect_processor",
  "effects": [
    {
      "effect": "minecraft:speed",
      "min_level": 2
    },
    {
      "effect": "minecraft:strength",
      "min_duration": 1200
    }
  ],
  "match_mode": "all",
  "aggregation": "sum",
  "on_match": "duration_seconds",
  "can_sell_on_no_match": false
}
```
