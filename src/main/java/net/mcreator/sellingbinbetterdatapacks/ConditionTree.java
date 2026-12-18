package net.mcreator.sellingbinbetterdatapacks;

import com.google.gson.*;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import net.minecraft.nbt.Tag;
import java.util.Map;
import java.util.Optional;

public final class ConditionTree {
    private ConditionTree() {}
    @FunctionalInterface private interface Node { boolean test(Map<String,Tag> values); }
    static final BoundedCache<String,Node> TREES = new BoundedCache<>(128);
    private static Node compiled(Dynamic<?> rule) {
        String json=rule.convert(JsonOps.INSTANCE).getValue().toString();
        // Large trees are not retained in the shared cache.
        if (json.length()>16384) return compile(JsonParser.parseString(json),0);
        return TREES.get(json, key -> compile(JsonParser.parseString(key),0));
    }
    public static boolean test(Dynamic<?> rule, Map<String,Tag> values) { return compiled(rule).test(values); }
    public static void validate(Dynamic<?> rule) { compiled(rule); }
    private static Node compile(JsonElement element, int depth) {
        if (depth > 32 || !element.isJsonObject()) throw new IllegalArgumentException("Invalid condition tree");
        JsonObject obj=element.getAsJsonObject();
        String op=obj.has("operator") ? obj.get("operator").getAsString() : "equals";
        if (op.equals("and") || op.equals("or") || op.equals("not")) {
            JsonArray children=obj.getAsJsonArray("conditions");
            if (children==null || children.isEmpty() || children.size()>128 || (op.equals("not") && children.size()!=1))
                throw new IllegalArgumentException("Invalid children for "+op);
            java.util.List<Node> nodes=new java.util.ArrayList<>();
            for (JsonElement child:children) nodes.add(compile(child,depth+1));
            var frozen=java.util.List.copyOf(nodes);
            return values -> {
                boolean result=op.equals("and");
                for (Node node:frozen) {
                    boolean matched=node.test(values);
                    if (op.equals("not")) return !matched;
                    if (op.equals("and")) result &= matched; else result |= matched;
                }
                return result;
            };
        }
        String input=obj.has("input") ? obj.get("input").getAsString() : "value";
        Optional<Dynamic<?>> expected=obj.has("value") ? Optional.of(new Dynamic<>(JsonOps.INSTANCE,obj.get("value"))) : Optional.empty();
        ValueMatcher matcher=new ValueMatcher(op,expected);
        matcher.validate();
        return values -> {
            if (!values.containsKey(input)) throw new IllegalArgumentException("Unknown condition input: "+input);
            return matcher.matches(values.get(input));
        };
    }
    public static String describe(Dynamic<?> rule) {
        try {
            String text = describe(rule.convert(JsonOps.INSTANCE).getValue(), 0);
            return text.length() > 300 ? text.substring(0, 297) + "..." : text;
        } catch (RuntimeException e) { return "Invalid condition"; }
    }
    private static String describe(JsonElement element, int depth) {
        if (depth > 32) return "...";
        JsonObject obj = element.getAsJsonObject();
        String op = obj.has("operator") ? obj.get("operator").getAsString() : "equals";
        if (op.equals("and") || op.equals("or") || op.equals("not")) {
            java.util.List<String> children = new java.util.ArrayList<>();
            for (JsonElement child : obj.getAsJsonArray("conditions")) {
                children.add(describe(child, depth + 1));
                if (children.size() >= 128) break;
            }
            return op.equals("not") ? "NOT (" + String.join(", ", children) + ")"
                : "(" + String.join(" " + op.toUpperCase(java.util.Locale.ROOT) + " ", children) + ")";
        }
        String input = obj.has("input") ? obj.get("input").getAsString() : "value";
        return input + " " + op + (obj.has("value") ? " " + obj.get("value") : "");
    }
}
