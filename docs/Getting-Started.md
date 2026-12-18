# Getting started

Create a folder in your world's `datapacks` directory:

```text
MyPrices/
  pack.mcmeta
  data/
    selling_bin/
      data_maps/
        item/
          selling_bin_value.json
```

`pack.mcmeta`:

```json
{
  "pack": {
    "pack_format": 48,
    "description": "My selling prices"
  }
}
```

`selling_bin_value.json`:

```json
{
  "values": {
    "minecraft:stick": {
      "base_value": 10,
      "processors": [
        {
          "type": "selling_bin_better_datapacks:nbt_reader_processor",
          "path": "test_value",
          "expression": "value * 2"
        }
      ]
    }
  }
}
```

Run `/reload`, then `/give @s minecraft:stick[minecraft:custom_data={test_value:50}]`.
The expected price is 110 per item before the global multiplier. Without the custom data it is 10.
Hold Shift while hovering the item, or hold the item and run `/betterdatapacks price` with operator permissions.

Use the exact processor namespace `selling_bin_better_datapacks`. The data map itself belongs to `selling_bin`, not the addon namespace.
Prices in examples are per item with global multiplier 1 unless noted. Processors execute in Selling Bin's configured order; any selling restriction can block the sale. A nonpositive final price is also ineligible. Avoid overlapping test datapacks defining the same item.

See [price modes](Price-Modes.md) and the individual processor pages for options.
