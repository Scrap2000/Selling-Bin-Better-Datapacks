package net.mcreator.sellingbinbetterdatapacks;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import java.math.BigDecimal;

public final class PlaceholderText {
    private static final Pattern TOKEN = Pattern.compile("\\{([A-Za-z_][A-Za-z0-9_]*)\\}");
    private PlaceholderText() {}
    public static String expand(String text, Map<String, ?> values) {
        Matcher m = TOKEN.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            Object value = values.get(m.group(1));
            m.appendReplacement(out, Matcher.quoteReplacement(value == null ? "N/A" : display(value)));
        }
        return m.appendTail(out).toString();
    }
    private static String display(Object value) {
        if (value instanceof Double d && Double.isFinite(d)) return BigDecimal.valueOf(d).stripTrailingZeros().toPlainString();
        return String.valueOf(value);
    }
}
