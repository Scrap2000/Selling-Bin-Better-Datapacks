# Custom descriptions

All processors support:

| Field | Default | Purpose |
|---|---|---|
| `description` | `[]` | Generic JEI/EMI text |
| `item_description` | Inherits description | Shift-hover text |
| `show_generated_description` | `true` | Include generated rules |
| `show_selling_status` | `true` | Include live eligibility message |

```json
{
  "description": [
    "&aFresh items sell at full price."
  ],
  "item_description": [
    "&7Stage: &f{value}",
    "&7After rule: &f{final_value}"
  ],
  "show_generated_description": false,
  "show_selling_status": false
}
```

The processor title remains visible when generated rules are hidden. Item text uses 60% font scale and wrapping; the Selling Bin JEI [!] tooltip is centered on screen. EMI receives generic descriptions through Selling Bin's integration, not the JEI-specific centering hook.

Use `&` or `§` followed by a standard Minecraft code: 0–9/a–f colors, k obfuscated, l bold, m strikethrough, n underline, o italic, r reset. `translate:key` at the start of a line uses a translation key from language resources.

## Live placeholders
Only item descriptions substitute `{name}` tokens. Generic descriptions do not have an item context. Unknown or missing tokens show `N/A`. Numeric doubles display without unnecessary trailing zeros.

- Shared item variables: see [Variables](Variables.md).
- `{base_value}`: original price; `{current_value}`: before this processor; `{adjustment}`: this processor's delta; `{final_value}`: after this processor, not necessarily the final sale price.
- `{can_sell}`: this processor allows sale (Yes/No); `{all_can_sell}`: all processors permit sale (Yes/No). These flags do not guarantee a positive final price.
- If any processor blocks selling, adjustment/current/final are unavailable; base price can still be shown.
- NBT Reader: primary and named values, lengths and existence flags; strings are displayed as text and structures as SNBT.
- Effect: effect-specific numeric variables, `{effect}` ID for first matching entry, `{matched}` status.
- Enchantment: enchantment-specific variables, `{enchantment}` ID for first matching entry, `{matched}` status.
- Durability: all shared durability variables.

Effect/enchantment entry placeholders describe the first matching entry; pricing adjustment reflects the configured aggregation. Live pricing is an estimate without a specific bin context and excludes the global multiplier.
