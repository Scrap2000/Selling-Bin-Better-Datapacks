# NBT Reader processor

ID: `selling_bin_better_datapacks:nbt_reader_processor`

Reads registered components through their persistent codecs; no dependency on the mod defining the component is required. Components without a persistent codec or missing values cannot be read. Some codecs require registry context.

## Configuration

| Field | Default | Meaning |
|---|---|---|
| `component` | `minecraft:custom_data` | Registered data component ID. |
| `path` | `""` | Path inside serialized component; empty reads root. |
| `nbt_key` | `""` | Legacy single compound key, used when path is empty. |
| `expression` | `""` | Normal pricing expression. |
| `match` | Absent | Typed primary-value match. |
| `on_match` | `""` | Pricing expression if matched. |
| `on_no_match` | `""` | Pricing expression if not matched. |
| `on_missing` | `""` | Pricing expression for missing primary value. |
| `sell_match` | Absent | Independent selling matcher; falls back to match. |
| `can_sell` | Absent | Numeric/logical selling condition. |
| `can_sell_on_match` | `true` | Allow when selling match succeeds. |
| `can_sell_on_no_match` | `true` | Allow when selling match fails. |
| `can_sell_on_missing` | `true` | Allow missing primary value in applicable branches. |
| `inputs` | `{}` | Map of named input definitions. |
| `condition` | Absent | Pricing condition tree. |
| `sell_condition` | Absent | Selling condition tree. |
| `lookup` | `{}` | Map of keys to expression strings. |
| `lookup_input` | `value` | Input used as lookup key. |
| `lookup_default` | Absent | Fallback expression if no lookup key matches. |
| `read_primary` | `true` | Enable primary component reading (see below). |

Also supports [shared price modes](../Price-Modes.md) and [description options](../Custom-Descriptions.md).

## Paths
- Empty string: entire component.
- `stage`, `food.stage`: compound keys.
- `effects[0].duration`: first list entry; `[-1]` selects last.
- `["literal.key"]`: quoted key containing a dot; escape JSON quotes when necessary.
- `effects[*].amplifier`: project every list/array entry.
- `groups[*].entries[*].score`: nested projections.
- `effects.length`: collection size; string length also works. A compound's actual `length` key takes precedence. The `length` variable for a compound counts its keys.

Missing projected fields are skipped; a reached wildcard with no results produces an empty list. A missing root returns missing. Mixed tag types in a wildcard result are rejected (NBT lists are homogeneous). Maximum path length 2,048 characters, 256 segments and 4,096 wildcard entries.

## Named inputs

```json
{
  "type": "selling_bin_better_datapacks:nbt_reader_processor",
  "read_primary": false,
  "inputs": {
    "stage": {
      "component": "fffoodspoilageandpreservation:spoilage",
      "path": "stage",
      "default": 0
    },
    "progress": {
      "component": "fffoodspoilageandpreservation:spoilage",
      "path": "progressTicks",
      "default": 0
    }
  },
  "expression": "-base_value * clamp(stage/4,0,1)",
  "can_sell": "stage < 4 && progress >= 0"
}
```

Each input has `component` (default `minecraft:custom_data`), `path` (default empty), and optional JSON `default`. A default counts as existing. Input names must match `[A-Za-z_][A-Za-z0-9_]*`; `value`, `length`, `count`, `base_value`, `current_value`, `true`, `false`, and names ending in `_length` or `_exists` are reserved. Numeric named inputs may override shared numeric variables.

With named inputs, primary reading is skipped unless a nonempty `path`/`nbt_key`, `match`, or `sell_match` is supplied; `read_primary: false` disables it altogether. Use that flag for built-in-only formulas. Named missing values use their own defaults, not `on_missing`.

## Pricing precedence
1. `condition` selects `on_match` or `on_no_match`.
2. Otherwise an existence matcher selects its branch even when missing.
3. Otherwise missing primary input selects `on_missing`.
4. Otherwise `match` selects a branch; without it, use `expression`.
5. A matching `lookup` entry or explicit `lookup_default` overrides the chosen formula.
6. An empty formula leaves price unchanged; otherwise evaluate and apply `mode`.

Selling precedence: `sell_condition` overrides `sell_match` (which otherwise falls back to `match`). The match/no-match flags apply to the selected rule. Missing primary values normally use `can_sell_on_missing`, except existence checks and applicable condition-tree cases. `can_sell` is an additional restriction when reached. Without a matcher the match/no-match flags do not themselves define a match. Use an explicit selling condition.

## Lookup tables

```json
{
  "type": "selling_bin_better_datapacks:nbt_reader_processor",
  "path": "quality",
  "mode": "multiply",
  "lookup": {
    "fresh": "1",
    "stale": "0.75",
    "spoiled": "0.25",
    "moldy": "0"
  },
  "lookup_default": "0.5"
}
```

Keys are strings. Numeric keys use normalized decimal spelling (`"2"`, not `"2.0"`); byte booleans prefer configured numeric `"0"`/`"1"` before `"false"`/`"true"`. String keys are case-sensitive. Lookup can select a named input or numeric built-in variable. Missing values use the fallback if provided; otherwise retain the normal expression. A zero price is not a substitute for an explicit selling rule.

## List expressions

```json
{
  "type": "selling_bin_better_datapacks:nbt_reader_processor",
  "path": "effects[*].amplifier",
  "expression": "sum_list(value) * 10"
}
```

See [Mathematics](../Mathematics.md) for all nine list functions and [Matching operators](../Matching-Operators.md) for typed conditions.
