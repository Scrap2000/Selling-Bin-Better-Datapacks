package net.mcreator.sellingbinbetterdatapacks;

import java.util.*;

/** Pure Java matching and arithmetic, shared by the processor and standalone tests. */
public final class EnchantmentRules {
    private EnchantmentRules() {}
    public record Enchantment(String id, int level) {}
    public record Rule(String id, int minLevel, int maxLevel) {
        public void validate() {
            if (id.isBlank() || minLevel < 1 || maxLevel < minLevel)
                throw new IllegalArgumentException("Invalid enchantment requirement: " + id);
        }
        public boolean matches(Enchantment e) {
            return (id.equals("*") || id.equals(e.id())) && e.level() >= minLevel && e.level() <= maxLevel;
        }
    }
    public record Result(boolean matched, List<Enchantment> selected, int total) {}
    public static Result match(List<Rule> rules, List<Enchantment> effects, String mode) {
        rules.forEach(Rule::validate);
        List<Enchantment> selected = effects.stream().filter(e -> rules.stream().anyMatch(r -> r.matches(e))).toList();
        boolean all = rules.stream().allMatch(r -> effects.stream().anyMatch(r::matches));
        boolean matched = switch (mode) {
            case "all" -> all;
            case "any" -> !selected.isEmpty();
            case "none" -> selected.isEmpty();
            case "exact" -> all && selected.size() == effects.size();
            default -> throw new IllegalArgumentException("Unknown match_mode: " + mode);
        };
        return new Result(matched, selected, effects.size());
    }
    public static Map<String, Double> vars(Enchantment e, Result result, int count) {
        Map<String, Double> v = new HashMap<>();
        v.put("level", e == null ? 0d : (double)e.level());
        v.put("total_level", (double)result.selected().stream().mapToLong(Enchantment::level).sum());
        v.put("enchantment_count", (double)result.total());
        v.put("matched_count", (double)result.selected().size());
        v.put("count", (double)count);
        return v;
    }
    public static double price(Result result, String onMatch, String onNoMatch, String aggregation, int base, int current, int count) {
        return price(result, onMatch, onNoMatch, aggregation, base, current, count, Map.of());
    }
    public static double price(Result result, String onMatch, String onNoMatch, String aggregation, int base, int current, int count, Map<String,Double> shared) {
        if (!result.matched() || result.selected().isEmpty())
            return evaluate(result.matched() ? onMatch : onNoMatch, null, result, base, current, count, shared);
        if (aggregation.equals("first")) return evaluate(onMatch, result.selected().get(0), result, base, current, count, shared);
        var values = result.selected().stream().mapToDouble(e -> evaluate(onMatch, e, result, base, current, count, shared));
        return switch (aggregation) {
            case "sum" -> values.sum();
            case "max" -> values.max().orElse(0);
            case "min" -> values.min().orElse(0);
            case "average" -> values.average().orElse(0);
            default -> throw new IllegalArgumentException("Unknown aggregation: " + aggregation);
        };
    }
    private static double evaluate(String formula, Enchantment effect, Result result, int base, int current, int count, Map<String,Double> shared) {
        var vars = new HashMap<>(shared);
        vars.putAll(vars(effect, result, count));
        vars.put("base_value", (double)base);
        vars.put("current_value", (double)current);
        return MathEvaluator.evaluate(formula, vars);
    }
}
