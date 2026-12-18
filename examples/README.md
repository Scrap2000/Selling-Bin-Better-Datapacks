# Example datapacks

Copy a folder below into your world's `datapacks` folder (or use its ZIP), then run `/reload`. Each includes a function to give labeled test items. Prices assume global multiplier 1 and no other rules.

| Example | Function after `/function better_datapacks_example:` |
|---|---|
| Food-Spoilage | `food_spoilage` |
| Potion-Pricing | `potion_pricing` |
| Enchanted-Equipment | `enchanted_equipment` |
| Durability-Pricing | `durability_pricing` |

Food spoilage requires the mod defining `fffoodspoilageandpreservation:spoilage` to see changing stages. Stage 4 is an illustrative cutoff, not verified against that mod; adjust it to the actual moldy stage. The example beef label does not assert a fixed price because spoilage changes. If the component is missing, the default rules leave the price unchanged and allow selling.

The examples are illustrative and have not been run in Minecraft as packaged. Each contains a complete data map and pack metadata.
