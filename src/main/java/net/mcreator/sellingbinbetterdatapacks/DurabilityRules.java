package net.mcreator.sellingbinbetterdatapacks;
import java.util.*;
public final class DurabilityRules {
    private DurabilityRules() {}
    public static Map<String, Double> vars(int damage, int maxDamage, boolean damageable, int count) {
        int max = Math.max(0, maxDamage);
        boolean has = damageable && max > 0;
        int d = has ? Math.max(0, Math.min(max, damage)) : 0;
        int remaining = has ? max - d : 0;
        double percent = has ? 100d * remaining / max : 100d;
        Map<String, Double> v = new HashMap<>();
        v.put("damage", (double)d); v.put("max_damage", (double)(has ? max : 0));
        v.put("durability", (double)remaining); v.put("remaining_durability", (double)remaining);
        v.put("durability_percent", percent); v.put("damage_percent", 100d-percent);
        v.put("is_damageable", has ? 1d : 0d); v.put("count", (double)count);
        return v;
    }
    public static int adjustment(double amount, int current) {
        if (!Double.isFinite(amount)) throw new IllegalArgumentException("Non-finite adjustment");
        long low = Math.max((long)Integer.MIN_VALUE, (long)Integer.MIN_VALUE-current);
        long high = Math.min((long)Integer.MAX_VALUE, (long)Integer.MAX_VALUE-current);
        return (int)Math.max(low, Math.min(high, Math.round(amount)));
    }
}
