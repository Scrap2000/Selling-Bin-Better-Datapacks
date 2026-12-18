package net.mcreator.sellingbinbetterdatapacks;
import java.util.*;
import java.math.BigDecimal;
public final class LookupKeys {
    private LookupKeys() {}
    public static String select(Map<String,String> entries, Optional<String> fallback, Object value, String otherwise) {
        String key = value == null ? null : value.toString();
        if (value instanceof Number n) key = new BigDecimal(n.toString()).stripTrailingZeros().toPlainString();
        if (key != null && entries.containsKey(key)) return entries.get(key);
        return fallback.orElse(otherwise);
    }
}
