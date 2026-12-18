# Variables

All four processors expose the following numerical item variables. Flags are 0 or 1.

| Variable | Meaning |
|---|---|
| `count` | Stack size (prices are still per item) |
| `base_value` | Original per-item price, pricing only |
| `current_value` | Price entering this processor, pricing only |
| `damage`, `max_damage` | Current damage and maximum damage |
| `durability`, `remaining_durability` | Remaining durability |
| `durability_percent`, `damage_percent` | Percent remaining/damaged, 0–100 |
| `is_damageable`, `is_unbreakable` | Damageable flag and presence of unbreakable component |
| `max_stack_size` | Maximum stack size |
| `enchantment_count` | Distinct applied/stored enchantment IDs |
| `total_enchantment_level` | Sum of highest levels per distinct ID |
| `is_enchanted` | Has at least one applied/stored enchantment |
| `effect_count` | Standard potion, stew and food effect entries |
| `has_custom_name` | Presence of CUSTOM_NAME, not ITEM_NAME |
| `component_count` | Number of effective components including defaults |
| `rarity` | Minecraft rarity ordinal: common 0, uncommon 1, rare 2, epic 3 |

## NBT Reader
`value` (numeric primary input), `length` (primary string/list/array length or compound key count), `value_exists` (0/1). Named numeric inputs are available directly, with `<name>_exists` and `<name>_length` where applicable. Missing primary `value` is zero during pricing, but is unavailable in selling conditions unless otherwise supplied. Strings and compounds are not numeric expression variables; use typed matches or lookup tables. Named input values can override shared variables.

## Effect processor
`duration` (ticks), `duration_seconds`, `duration_minutes`, `amplifier` (0-based), `level` (1-based), `ambient`, `show_particles`, `show_icon`, `infinite`, `probability` (0–1), `effect_count`, `matched_count`.

## Enchantment processor
`level`, `total_level` (sum of selected enchantment levels), `enchantment_count`, `matched_count`.

## Durability processor
Uses the shared durability variables. Non-damageable items report 100% remaining but zero absolute durability.

## Scope
Pricing variables are unavailable in processor selling conditions. Debug `evaluate` supplies base/current as the original price, not a running processor subtotal. Custom description placeholders additionally support strings and status labels; see [Custom descriptions](Custom-Descriptions.md).
