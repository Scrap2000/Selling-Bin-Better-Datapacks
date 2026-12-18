package net.mcreator.sellingbinbetterdatapacks;

import com.google.gson.*;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.nbt.*;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

public final class ValueMatcher {
    private static final Set<String> OPERATORS = Set.of("equals", "not_equals", "equals_ignore_case", "greater_than", "greater_than_or_equal", "less_than", "less_than_or_equal", "contains", "not_contains", "starts_with", "ends_with", "regex", "exists", "not_exists", "in", "not_in", "between", "contains_all", "contains_any", "contains_ignore_case", "is_type");
    public static final Codec<ValueMatcher> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.STRING.optionalFieldOf("operator", "equals").forGetter(v -> v.operator),
        Codec.PASSTHROUGH.optionalFieldOf("value").forGetter(v -> v.expected)
    ).apply(i, ValueMatcher::new));

    static final BoundedCache<String,Pattern> REGEX = new BoundedCache<>(128);
    private final String operator;
    private final Optional<Dynamic<?>> expected;
    private final JsonElement json;
    private final Pattern pattern;
    private final String patternError;

    public ValueMatcher(String operator, Optional<Dynamic<?>> expected) {
        this.operator = operator;
        this.expected = expected;
        this.json = expected.map(d -> d.convert(JsonOps.INSTANCE).getValue()).orElse(JsonNull.INSTANCE);
        Pattern compiled = null;
        String error = null;
        if (operator.equals("regex") && isString(json)) {
            try { compiled = json.getAsString().length() > 4096 ? Pattern.compile(json.getAsString()) : REGEX.get(json.getAsString(), Pattern::compile); }
            catch (java.util.regex.PatternSyntaxException e) { error = e.getDescription(); }
        }
        this.pattern = compiled;
        this.patternError = error;
    }

    public String describe() { return operator + (expected.isPresent() ? " " + json : ""); }

    public boolean checksExistence() { return operator.equals("exists") || operator.equals("not_exists"); }

    public void validate() {
        if (patternError != null) throw new IllegalArgumentException("Invalid regex: " + patternError);
        if (!OPERATORS.contains(operator)) throw new IllegalArgumentException("Unknown match operator: " + operator);
        if (!checksExistence() && expected.isEmpty()) throw new IllegalArgumentException("Match requires a value");
    }

    public boolean matches(Tag actual) {
        validate();
        if (operator.equals("exists")) return actual != null;
        if (operator.equals("not_exists")) return actual == null;
        if (actual == null) return false;
        return switch (operator) {
            case "equals" -> equal(actual, json);
            case "not_equals" -> !equal(actual, json);
            case "equals_ignore_case" -> actual instanceof StringTag s && isString(json) && s.getAsString().equalsIgnoreCase(json.getAsString());
            case "greater_than", "greater_than_or_equal", "less_than", "less_than_or_equal" -> compare(actual, json, operator);
            case "contains" -> contains(actual, json);
            case "not_contains" -> !contains(actual, json);
            case "starts_with" -> actual instanceof StringTag s && isString(json) && s.getAsString().startsWith(json.getAsString());
            case "ends_with" -> actual instanceof StringTag s && isString(json) && s.getAsString().endsWith(json.getAsString());
            case "regex" -> actual instanceof StringTag s && pattern != null && pattern.matcher(s.getAsString()).matches();
            case "between" -> between(actual, json);
            case "contains_all" -> containsGroup(actual, json, true);
            case "contains_any" -> containsGroup(actual, json, false);
            case "contains_ignore_case" -> actual instanceof StringTag s && isString(json)
                && s.getAsString().toLowerCase(java.util.Locale.ROOT).contains(json.getAsString().toLowerCase(java.util.Locale.ROOT));
            case "is_type" -> isType(actual, json);
            case "in" -> in(actual, json);
            case "not_in" -> !in(actual, json);
            default -> false;
        };
    }

    private static boolean isString(JsonElement j) { return j.isJsonPrimitive() && j.getAsJsonPrimitive().isString(); }
    private static boolean isNumber(JsonElement j) { return j.isJsonPrimitive() && j.getAsJsonPrimitive().isNumber(); }
    private static BigDecimal decimal(NumericTag n) { return new BigDecimal(n.getAsNumber().toString()); }

    private static boolean equal(Tag a, JsonElement b) {
        if (a instanceof NumericTag n) {
            if (isNumber(b)) return decimal(n).compareTo(b.getAsBigDecimal()) == 0;
            if (b.isJsonPrimitive() && b.getAsJsonPrimitive().isBoolean() && n instanceof ByteTag)
                return n.getAsByte() == (b.getAsBoolean() ? 1 : 0);
            return false;
        }
        if (a instanceof StringTag s) return isString(b) && s.getAsString().equals(b.getAsString());
        if (a instanceof CollectionTag<?> list && b.isJsonArray()) {
            JsonArray arr = b.getAsJsonArray();
            if (list.size() != arr.size()) return false;
            for (int i = 0; i < list.size(); i++) if (!equal(list.get(i), arr.get(i))) return false;
            return true;
        }
        if (a instanceof CompoundTag c && b.isJsonObject()) {
            JsonObject obj = b.getAsJsonObject();
            if (c.getAllKeys().size() != obj.size()) return false;
            for (String k : c.getAllKeys()) if (!obj.has(k) || !equal(c.get(k), obj.get(k))) return false;
            return true;
        }
        return false;
    }

    private static boolean compare(Tag a, JsonElement b, String op) {
        if (!(a instanceof NumericTag n) || !isNumber(b)) return false;
        int c = decimal(n).compareTo(b.getAsBigDecimal());
        return switch (op) {
            case "greater_than" -> c > 0;
            case "greater_than_or_equal" -> c >= 0;
            case "less_than" -> c < 0;
            case "less_than_or_equal" -> c <= 0;
            default -> false;
        };
    }

    private static boolean contains(Tag a, JsonElement b) {
        if (a instanceof StringTag s && isString(b)) return s.getAsString().contains(b.getAsString());
        if (a instanceof CollectionTag<?> list) {
            for (int i = 0; i < list.size(); i++) if (equal(list.get(i), b)) return true;
        }
        if (a instanceof CompoundTag c) {
            if (isString(b)) return c.contains(b.getAsString());
            if (b.isJsonObject()) {
                for (var e : b.getAsJsonObject().entrySet()) if (!c.contains(e.getKey()) || !equal(c.get(e.getKey()), e.getValue())) return false;
                return true;
            }
        }
        return false;
    }

    private static boolean between(Tag a, JsonElement b) {
        if (!b.isJsonArray() || b.getAsJsonArray().size() != 2) throw new IllegalArgumentException("between requires [minimum, maximum]");
        JsonArray bounds = b.getAsJsonArray();
        if (!isNumber(bounds.get(0)) || !isNumber(bounds.get(1))) throw new IllegalArgumentException("between bounds must be numbers");
        BigDecimal low = bounds.get(0).getAsBigDecimal(), high = bounds.get(1).getAsBigDecimal();
        if (low.compareTo(high) > 0) throw new IllegalArgumentException("between minimum exceeds maximum");
        if (!(a instanceof NumericTag n)) return false;
        BigDecimal v = decimal(n);
        return v.compareTo(low) >= 0 && v.compareTo(high) <= 0;
    }

    private static boolean containsGroup(Tag a, JsonElement b, boolean all) {
        if (!b.isJsonArray() || b.getAsJsonArray().size() == 0) throw new IllegalArgumentException("contains_all / contains_any requires a nonempty array");
        for (JsonElement entry : b.getAsJsonArray()) {
            boolean found = contains(a, entry);
            if (all && !found) return false;
            if (!all && found) return true;
        }
        return all;
    }

    private static boolean isType(Tag a, JsonElement b) {
        if (!isString(b)) throw new IllegalArgumentException("is_type requires a type name");
        return switch (b.getAsString()) {
            case "number" -> a instanceof NumericTag;
            case "byte" -> a instanceof ByteTag;
            case "short" -> a instanceof ShortTag;
            case "int", "integer" -> a instanceof IntTag;
            case "long" -> a instanceof LongTag;
            case "float" -> a instanceof FloatTag;
            case "double" -> a instanceof DoubleTag;
            case "string" -> a instanceof StringTag;
            case "boolean" -> a instanceof ByteTag n && (n.getAsByte() == 0 || n.getAsByte() == 1);
            case "list" -> a instanceof ListTag;
            case "array" -> a instanceof ByteArrayTag || a instanceof IntArrayTag || a instanceof LongArrayTag;
            case "byte_array" -> a instanceof ByteArrayTag;
            case "int_array" -> a instanceof IntArrayTag;
            case "long_array" -> a instanceof LongArrayTag;
            case "compound" -> a instanceof CompoundTag;
            default -> throw new IllegalArgumentException("Unknown NBT type: " + b.getAsString());
        };
    }

    private static boolean in(Tag a, JsonElement b) {
        if (!b.isJsonArray()) throw new IllegalArgumentException("in / not_in requires an array");
        for (JsonElement option : b.getAsJsonArray()) if (equal(a, option)) return true;
        return false;
    }
}
