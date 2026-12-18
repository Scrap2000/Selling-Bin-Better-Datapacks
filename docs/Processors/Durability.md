# Durability processor

ID: `selling_bin_better_datapacks:durability_processor`

```json
{
  "type": "selling_bin_better_datapacks:durability_processor",
  "mode": "multiply",
  "expression": "durability_percent / 100",
  "can_sell": "durability_percent >= 10"
}
```

## Configuration

| Field | Default | Meaning |
|---|---|---|
| `expression` | `""` | Pricing expression for damageable items. |
| `on_missing` | `""` | Pricing expression for non-damageable items. |
| `can_sell` | Absent | Selling condition for damageable items. |
| `can_sell_on_missing` | `true` | Allow non-damageable items. |

Also supports [price modes](../Price-Modes.md) and [descriptions](../Custom-Descriptions.md).

Durability percentage is remaining durability from 0 to 100. Damage is clamped to the range 0 to maximum. Non-damageable items (including those Minecraft treats as unbreakable) have zero damage, maximum and remaining durability, 100% durability percentage, and 0% damage percentage; the missing branch is used instead of normal pricing. `can_sell` is bypassed in that branch in favor of `can_sell_on_missing`.

Combine this with an enchantment processor to discount used tools and add a bonus for enchantments. The order matters when using non-additive modes.
