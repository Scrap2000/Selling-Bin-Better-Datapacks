package net.mcreator.sellingbinbetterdatapacks;

import java.math.BigDecimal;
import java.util.*;

/** Typed list inputs kept alongside the existing numeric expression variables. */
public final class ListFunctions {
    private ListFunctions() {}
    public static final class Context extends HashMap<String, Double> {
        private final Map<String, List<?>> lists = new HashMap<>();
        public Context(Map<String, Double> numbers) { super(numbers); }
        public void putList(String name, List<?> values) {
            if (values.size() > 4096) throw new IllegalArgumentException("List exceeds 4096 entries: " + name);
            lists.put(name, List.copyOf(values));
        }
        List<?> list(String name) {
            List<?> list = lists.get(name);
            if (list == null) throw new IllegalArgumentException("Unavailable list: " + name);
            return list;
        }
    }
    public static boolean supports(String function) {
        return switch (function) {
            case "sum_list", "avg_list", "min_list", "max_list", "count_list", "unique_count", "count_matches", "median_list", "product_list" -> true;
            default -> false;
        };
    }
    private static Object canonical(Object value) {
        if (value instanceof Number n) return new BigDecimal(n.toString()).stripTrailingZeros();
        return value;
    }
    private static boolean matches(Object value, Object expected) {
        if (expected instanceof Boolean b && value instanceof Byte n) return n == (b ? 1 : 0);
        return Objects.equals(canonical(value), canonical(expected));
    }
    public static double evaluate(String function, Map<String,Double> variables, String input, Object expected) {
        if (!(variables instanceof Context context)) throw new IllegalArgumentException("List functions require an NBT list input");
        List<?> list = context.list(input);
        if (function.equals("count_list")) return list.size();
        if (function.equals("unique_count")) return list.stream().map(ListFunctions::canonical).distinct().count();
        if (function.equals("count_matches")) return list.stream().filter(v -> matches(v, expected)).count();
        double[] numbers = list.stream().filter(Number.class::isInstance).mapToDouble(v -> ((Number)v).doubleValue()).toArray();
        if (numbers.length != list.size()) throw new IllegalArgumentException("Non-numeric entry in list: " + input);
        for (double n : numbers) if (!Double.isFinite(n)) throw new IllegalArgumentException("Non-finite list entry");
        if (numbers.length == 0) return 0;
        return switch (function) {
            case "sum_list" -> Arrays.stream(numbers).sum();
            case "avg_list" -> Arrays.stream(numbers).average().orElse(0);
            case "min_list" -> Arrays.stream(numbers).min().orElse(0);
            case "max_list" -> Arrays.stream(numbers).max().orElse(0);
            case "product_list" -> Arrays.stream(numbers).reduce(1, (a,b) -> a*b);
            case "median_list" -> {
                Arrays.sort(numbers);
                int middle = numbers.length/2;
                yield numbers.length%2 == 1 ? numbers[middle] : numbers[middle-1]/2 + numbers[middle]/2;
            }
            default -> throw new IllegalArgumentException("Unknown list function: " + function);
        };
    }
}
