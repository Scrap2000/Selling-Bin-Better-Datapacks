# Enchantment processor

ID: `selling_bin_better_datapacks:enchantment_processor`

Reads applied and stored enchantments (including enchanted books). Duplicate IDs use the highest level. Entries are sorted by ID, so `first` is deterministic.

```json
{
  "type": "selling_bin_better_datapacks:enchantment_processor",
  "enchantment": "minecraft:efficiency",
  "on_match": "level * 20"
}
```

## Configuration

| Field | Default | Meaning |
|---|---|---|
| `enchantment` | `"*"` | Enchantment ID or any enchantment. |
| `min_level` | `1` | Minimum level. |
| `max_level` | `2147483647` | Maximum level. |
| `enchantments` | `[]` | List of requirements, each with required enchantment ID and optional level limits. |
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


Example: reject items with a binding curse:

```json
{
  "type": "selling_bin_better_datapacks:enchantment_processor",
  "enchantment": "minecraft:binding_curse",
  "can_sell_on_match": false
}
```
