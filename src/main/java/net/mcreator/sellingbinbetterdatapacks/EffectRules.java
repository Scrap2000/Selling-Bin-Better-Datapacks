package net.mcreator.sellingbinbetterdatapacks;

import java.util.*;

/** Pure Java matching and arithmetic, shared by the processor and standalone tests. */
public final class EffectRules {
    private EffectRules() {}
    public record Effect(String id, int duration, int amplifier, boolean ambient,
                         boolean particles, boolean icon, double probability) {
        public int level() { return amplifier + 1; }
        public boolean infinite() { return duration == -1; }
    }
    public record Rule(String id, int minLevel, int maxLevel, int minDuration, int maxDuration) {
        public void validate() {
            if (id.isBlank() || minLevel < 1 || maxLevel < minLevel || minDuration < 0 || maxDuration < -1 || (maxDuration != -1 && maxDuration < minDuration))
                throw new IllegalArgumentException("Invalid effect requirement: " + id);
        }
        public boolean matches(Effect e) {
            return (id.equals("*") || id.equals(e.id())) && e.level() >= minLevel && e.level() <= maxLevel
                && (e.infinite() ? maxDuration == -1 : e.duration() >= minDuration && (maxDuration == -1 || e.duration() <= maxDuration));
        }
    }
    public record Result(boolean matched, List<Effect> selected, int total) {}
    public static Result match(List<Rule> rules, List<Effect> effects, String mode) {
        rules.forEach(Rule::validate);
        List<Effect> selected = effects.stream().filter(e -> rules.stream().anyMatch(r -> r.matches(e))).toList();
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
    public static Map<String, Double> vars(Effect e, Result result, int count) {
        Map<String, Double> v = new HashMap<>();
        v.put("duration", e == null ? 0d : (double)e.duration());
        v.put("duration_seconds", e == null ? 0d : e.duration()/20d);
        v.put("duration_minutes", e == null ? 0d : e.duration()/1200d);
        v.put("amplifier", e == null ? 0d : (double)e.amplifier());
        v.put("level", e == null ? 0d : (double)e.level());
        v.put("ambient", e != null && e.ambient() ? 1d : 0d);
        v.put("show_particles", e != null && e.particles() ? 1d : 0d);
        v.put("show_icon", e != null && e.icon() ? 1d : 0d);
        v.put("infinite", e != null && e.infinite() ? 1d : 0d);
        v.put("probability", e == null ? 0d : e.probability());
        v.put("effect_count", (double)result.total());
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
    private static double evaluate(String formula, Effect effect, Result result, int base, int current, int count, Map<String,Double> shared) {
        var vars = new HashMap<>(shared);
        vars.putAll(vars(effect, result, count));
        vars.put("base_value", (double)base);
        vars.put("current_value", (double)current);
        return MathEvaluator.evaluate(formula, vars);
    }
}
