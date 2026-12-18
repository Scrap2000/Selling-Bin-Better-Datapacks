# Matching operators

A matcher has `operator` (default `equals`) and `value` (required except for existence checks). Expected values are JSON numbers, strings, booleans, arrays or objects as appropriate.

| Operator | Meaning |
|---|---|
| `equals` | Exact recursive equality; numeric types compare by value. |
| `not_equals` | Inverse equality for present values. |
| `equals_ignore_case` | Case-insensitive string equality. |
| `greater_than` | Numeric >. |
| `greater_than_or_equal` | Numeric >=. |
| `less_than` | Numeric <. |
| `less_than_or_equal` | Numeric <=. |
| `contains` | Substring, collection member, compound key or matching subset of compound fields. |
| `not_contains` | Inverse contains for present values. |
| `starts_with` | String prefix. |
| `ends_with` | String suffix. |
| `regex` | Java regex full-string match, not substring search. |
| `exists` | Value present; no expected value needed. |
| `not_exists` | Value absent; no expected value needed. |
| `in` | Equals any entry of JSON array. |
| `not_in` | Equals no entry of JSON array. |
| `between` | Inclusive numeric [min,max]. |
| `contains_all` | Contains every entry of a nonempty JSON array. |
| `contains_any` | Contains any entry of a nonempty JSON array. |
| `contains_ignore_case` | Case-insensitive substring. |
| `is_type` | NBT type name. |

Types: `number`, `byte`, `short`, `int`/`integer`, `long`, `float`, `double`, `string`, `boolean`, `list`, `array`, `byte_array`, `int_array`, `long_array`, `compound`. Boolean matching recognizes NBT bytes 0 and 1. Equality for compounds requires the exact key set; `contains` supports a subset. Array equality is ordered. Missing values return false even for negative operators, except `not_exists`; primary missing handling can select a different branch before matching.

## Condition trees

```json
{
  "operator": "and",
  "conditions": [
    {
      "input": "quality",
      "operator": "equals",
      "value": "premium"
    },
    {
      "operator": "not",
      "conditions": [
        {
          "input": "stage",
          "operator": "greater_than_or_equal",
          "value": 4
        }
      ]
    }
  ]
}
```

Use in `condition` for pricing or `sell_condition` for eligibility. Leaves default to `input: "value"` and `operator: "equals"`. Internal nodes use `and`, `or`, `not` with `conditions` arrays. NOT requires exactly one child; AND/OR require 1–128 children. Depth limit is 32. Unlike mathematical logical expressions, these trees evaluate every child (no short-circuit).
