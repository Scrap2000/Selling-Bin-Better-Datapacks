package net.mcreator.sellingbinbetterdatapacks;

/** Converts the evaluated result to the integer adjustment Selling Bin expects. */
public final class PriceMode {
    private PriceMode() {}
    public static String validate(String mode) {
        return switch (mode) {
            case "add", "subtract", "multiply", "divide", "set", "percentage" -> mode;
            default -> throw new IllegalArgumentException("Unknown price mode: " + mode);
        };
    }
    public static String describe(String formula) { return formula.isEmpty() ? "unchanged" : formula; }
    public static int adjustment(String mode, double value, int current) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException("Non-finite price expression");
        double delta = switch (validate(mode)) {
            case "add" -> value;
            case "subtract" -> -value;
            case "multiply" -> current * value - current;
            case "divide" -> {
                if (value == 0) throw new IllegalArgumentException("Cannot divide price by zero");
                yield current / value - current;
            }
            case "set" -> value - current;
            case "percentage" -> current * (value / 100.0);
            default -> throw new IllegalArgumentException("Unknown price mode");
        };
        return DurabilityRules.adjustment(delta, current);
    }
}
