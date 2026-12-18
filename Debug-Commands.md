# Debug commands

Require permission level 2. Hold the item in your main hand unless using cache commands. Commands are read-only with respect to inventory and do not execute a sale.

| Command after `/betterdatapacks` | Purpose |
|---|---|
| `inspect` | Component values and nested paths |
| `components` | Component IDs |
| `read <component> [path]` | Read root or path |
| `evaluate <expression>` | Math using shared item variables |
| `evaluate_value <component> <path> <expression>` | Read a value and evaluate; quote path if needed |
| `price` | Base, eligibility, sequential adjustments, global multiplier and stack estimate |
| `validate` | Loaded configuration checks and runtime pricing |
| `effects` | Standard effects, level, duration, probability |
| `enchantments` | Applied/stored enchantments |
| `durability` | Durability and flags |
| `variables` | Shared numeric variables |
| `cache` | Cache statistics |
| `cache clear` | Clear caches |

Examples:

```mcfunction
/betterdatapacks inspect
/betterdatapacks read minecraft:custom_data scores[*]
/betterdatapacks evaluate_value minecraft:custom_data "scores" sum_list(value)
/betterdatapacks evaluate if(is_enchanted,100,50)
/betterdatapacks price
/betterdatapacks validate
/betterdatapacks cache
```

Clickable aqua output copies IDs, paths and values where provided. Inspection output is bounded and long values can be truncated. `evaluate_value` supports list functions and numeric values; `evaluate` uses original base value for both pricing variables.

Price is calculated in the held item/player context, with no specific block entity. Validation checks loaded addon rules, including syntax and inactive branches, but not raw JSON decode errors, all unknown variables, runtime types or every internally caught error.

Caches store compiled instructions, never item values or prices. Capacities: expressions 512, conditions 512, paths 512, regex 128, condition trees 128. Shared server caches clear on reload. Remote client caches may retain bounded immutable entries.
