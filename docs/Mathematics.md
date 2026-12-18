# Mathematical expressions

Expressions are JSON strings, evaluated as Java doubles, not JavaScript or arbitrary code. Names are case-sensitive. Decimal and scientific notation are supported. Use `+`, `-`, `*`, `/`, `%` (remainder), `^` (power), unary signs and parentheses. Multiplication and division precede addition; powers associate right-to-left. No implicit multiplication.

Conditions accept `<`, `<=`, `>`, `>=`, `==`, `!=`, `!`, `&&`, `||`, parentheses, `true`, `false`, or a numeric expression (nonzero is true). Use comparisons inside conditions or `if()`, not as standalone arithmetic. `if(condition, yes, no)` evaluates only its chosen branch. Logical AND/OR short-circuit. Validation inspects both branches.

## Numeric functions

| Function | Meaning |
|---|---|
| `min(a,b)`, `max(a,b)` | Smaller/larger value |
| `pow(a,b)` | Power |
| `clamp(x,min,max)` | Limit to inclusive bounds |
| `lerp(a,b,t)` | a + (b-a)*t, without clamping |
| `map(x,inMin,inMax,outMin,outMax)` | Linear range conversion, without clamping |
| `smoothstep(min,max,x)` | Clamped cubic transition from 0 to 1 |
| `between(x,min,max)` | 1 if in inclusive range, else 0 |
| `step(edge,x)` | 1 if x >= edge, else 0 |
| `hypot(x,y)` | Square root of x²+y² |
| `abs(x)` | Absolute value |
| `sqrt(x)` | Square root |
| `round(x)` | Java Math.round, ties toward positive infinity |
| `floor(x)`, `ceil(x)` | Round down/up |
| `trunc(x)` | Round toward zero |
| `sign(x)` | -1, 0 or 1 |
| `log(x)`, `log10(x)` | Natural/base-10 logarithm |
| `exp(x)` | e raised to x |
| `sum(a,b,...)`, `avg(a,b,...)` | Sum/mean; at least one argument |
| `if(condition,a,b)` | Conditional expression |

## List functions (NBT Reader and evaluate_value command)

Input is a list variable name, not a quoted name or arbitrary list literal.

| Function | Result for [1,2,2,5] |
|---|---:|
| `sum_list(value)` | 10 |
| `avg_list(value)` | 2.5 |
| `min_list(value)` | 1 |
| `max_list(value)` | 5 |
| `count_list(value)` | 4 |
| `unique_count(value)` | 3 |
| `count_matches(value,2)` | 2 |
| `median_list(value)` | 2 |
| `product_list(value)` | 20 |

Numeric functions require every entry to be numeric. Empty lists return zero, including product. Missing lists are not empty lists; guard using `if(value_exists, sum_list(value), 0)` or a suitable named default. `count_matches` supports numeric expressions, exact decimal literals, quoted strings (single/double), and boolean literals (byte 0/1). `unique_count` supports nested NBT structures. Limit: 4,096 entries. Large numbers can lose precision in arithmetic; typed matching and literal list matching preserve decimal comparison where supported.

Example: `if(count_matches(value,'rare') > 0, 50, 0)`.

## Errors
Non-finite arithmetic, missing numeric variables, invalid function names or invalid argument counts are errors. Expressions have a 4,096-character limit and nesting limits. Invalid pricing returns no adjustment; invalid selling conditions reject the item when evaluated. Warnings are suppressed after the first warning per relevant processor instance.
