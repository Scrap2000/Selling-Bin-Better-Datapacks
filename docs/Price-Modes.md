# Price modes

All four processors accept `mode` (default `add`). Let C be the price entering the processor and R the selected expression result.

| Mode | New price before rounding | Example (C=100) |
|---|---|---|
| `add` | C + R | R=25 -> 125 |
| `subtract` | C - R | R=25 -> 75 |
| `multiply` | C * R | R=0.75 -> 75 |
| `divide` | C / R | R=2 -> 50 |
| `set` | R | R=40 -> 40 |
| `percentage` | C * (1 + R/100) | R=-25 -> 75 |

Internally the processor returns the rounded integer **adjustment**, not the new price. The adjustment uses Java Math.round and is bounded to avoid integer overflow in the adjustment and sum. For example, rounding -2.5 yields -2. Multiple processors are order-dependent. Effect/enchantment aggregation takes place before applying the price mode once.

An empty or omitted pricing branch leaves the price unchanged in every mode. An explicit `"0"` does not: multiply/set can set the price to zero and divide by zero is invalid. Errors return no adjustment.

Selling eligibility is checked separately before pricing. A nonpositive final price is not eligible for bin placement. Selling Bin's global multiplier applies after the processor subtotal; live processor placeholders exclude it. `/betterdatapacks price` displays the global multiplier and a stack estimate.
