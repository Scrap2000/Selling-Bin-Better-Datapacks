package net.mcreator.sellingbinbetterdatapacks;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import net.minecraft.ChatFormatting;
import java.util.ArrayList;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.sellingbin.processors.AbstractProcessor;
import com.mojang.logging.LogUtils;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.registries.DeferredHolder;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

public class NBTReaderProcessor extends AbstractProcessor implements DescribedProcessor {
    private final String component, path, legacyKey, expression, onMatch, onNoMatch, onMissing;
    private final Optional<ValueMatcher> match, sellMatch;
    private final Optional<String> canSellExpression;
    private final boolean sellOnMatch, sellOnNoMatch, sellOnMissing;
    private final Map<String, NamedInput> inputs;
    private final Optional<Dynamic<?>> condition, sellCondition;
    private final AtomicBoolean sellWarned = new AtomicBoolean();
    private LookupOptions lookup = LookupOptions.DEFAULT;
    private String priceMode = "add";
    private DescriptionOptions descriptions = DescriptionOptions.DEFAULT;
    private final AtomicBoolean warned = new AtomicBoolean();

    public NBTReaderProcessor() {
        this("minecraft:custom_data", "", "", "", Optional.empty(), "", "", "", Optional.empty(), Optional.empty(), true, true, true, Map.of(), Optional.empty(), Optional.empty());
    }

    public NBTReaderProcessor(String component, String path, String legacyKey, String expression,
                              Optional<ValueMatcher> match, String onMatch, String onNoMatch, String onMissing,
                              Optional<ValueMatcher> sellMatch, Optional<String> canSellExpression,
                              boolean sellOnMatch, boolean sellOnNoMatch, boolean sellOnMissing,
                              Map<String, NamedInput> inputs, Optional<Dynamic<?>> condition, Optional<Dynamic<?>> sellCondition) {
        this.component = component;
        this.path = path;
        this.legacyKey = legacyKey;
        this.expression = expression;
        this.match = match;
        this.onMatch = onMatch;
        this.onNoMatch = onNoMatch;
        this.onMissing = onMissing;
        this.sellMatch = sellMatch;
        this.canSellExpression = canSellExpression;
        this.sellOnMatch = sellOnMatch;
        this.sellOnNoMatch = sellOnNoMatch;
        this.sellOnMissing = sellOnMissing;
        this.inputs = Map.copyOf(inputs);
        this.condition = condition;
        this.sellCondition = sellCondition;
    }

    private static final MapCodec<NBTReaderProcessor> BASE_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.STRING.optionalFieldOf("component", "minecraft:custom_data").forGetter(p -> p.component),
        Codec.STRING.optionalFieldOf("path", "").forGetter(p -> p.path),
        Codec.STRING.optionalFieldOf("nbt_key", "").forGetter(p -> p.legacyKey),
        Codec.STRING.optionalFieldOf("expression", "").forGetter(p -> p.expression),
        ValueMatcher.CODEC.optionalFieldOf("match").forGetter(p -> p.match),
        Codec.STRING.optionalFieldOf("on_match", "").forGetter(p -> p.onMatch),
        Codec.STRING.optionalFieldOf("on_no_match", "").forGetter(p -> p.onNoMatch),
        Codec.STRING.optionalFieldOf("on_missing", "").forGetter(p -> p.onMissing),
        ValueMatcher.CODEC.optionalFieldOf("sell_match").forGetter(p -> p.sellMatch),
        Codec.STRING.optionalFieldOf("can_sell").forGetter(p -> p.canSellExpression),
        Codec.BOOL.optionalFieldOf("can_sell_on_match", true).forGetter(p -> p.sellOnMatch),
        Codec.BOOL.optionalFieldOf("can_sell_on_no_match", true).forGetter(p -> p.sellOnNoMatch),
        Codec.BOOL.optionalFieldOf("can_sell_on_missing", true).forGetter(p -> p.sellOnMissing),
        Codec.unboundedMap(Codec.STRING, NamedInput.CODEC).optionalFieldOf("inputs", Map.of()).forGetter(p -> p.inputs),
        Codec.PASSTHROUGH.optionalFieldOf("condition").forGetter(p -> p.condition),
        Codec.PASSTHROUGH.optionalFieldOf("sell_condition").forGetter(p -> p.sellCondition)
    ).apply(i, NBTReaderProcessor::new));
    public static final MapCodec<NBTReaderProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        BASE_CODEC.forGetter(p -> p),
        Codec.STRING.optionalFieldOf("mode", "add").forGetter(p -> p.priceMode),
        DescriptionOptions.CODEC.forGetter(p -> p.descriptions),
        LookupOptions.CODEC.forGetter(p -> p.lookup)
    ).apply(i, (p, mode, descriptions, lookup) -> { p.priceMode = mode; p.descriptions = descriptions; p.lookup = lookup; return p; }));

    @Override public MapCodec<? extends AbstractProcessor> codec() { return CODEC; }
    @Override public DeferredHolder<AbstractProcessor, AbstractProcessor> getRegistryHolder() { return ProcessorRegistry.NBT_READER; }
    @Override public boolean showDescriptionOnEmi() { return true; }
    // Keep descriptions independent of client-only font and recipe-viewer classes.
    private static final int DESCRIPTION_LINE_WIDTH = 38;
    private static final int DESCRIPTION_MAX_LINES = 12;

    private static void descriptionLine(List<Component> lines, String text, ChatFormatting color) {
        if (lines.size() > DESCRIPTION_MAX_LINES) return;
        String remaining = text.replaceAll("\\s+", " ").trim();
        while (!remaining.isEmpty() && lines.size() < DESCRIPTION_MAX_LINES) {
            int end = Math.min(DESCRIPTION_LINE_WIDTH, remaining.length());
            if (end < remaining.length()) {
                int space = remaining.lastIndexOf(' ', end);
                if (space >= end / 2) end = space;
                // Avoid splitting a UTF-16 surrogate pair.
                if (Character.isHighSurrogate(remaining.charAt(end - 1))) end--;
            }
            lines.add(Component.literal(remaining.substring(0, end)).withStyle(color));
            remaining = remaining.substring(end).stripLeading();
        }
        if (!remaining.isEmpty() && lines.size() == DESCRIPTION_MAX_LINES)
            lines.add(Component.literal("...").withStyle(ChatFormatting.GRAY));
    }

    @Override public List<String> configurationErrors() {
        ConfigChecks checks=new ConfigChecks();
        checks.priceMode(priceMode);
        checks.expression("expression",expression);
        checks.expression("on_match",onMatch); checks.expression("on_no_match",onNoMatch); checks.expression("on_missing",onMissing);
        canSellExpression.ifPresent(v -> checks.condition("can_sell",v));
        match.ifPresent(v -> checks.check("match",v::validate)); sellMatch.ifPresent(v -> checks.check("sell_match",v::validate));
        condition.ifPresent(v -> checks.check("condition",()->ConditionTree.validate(v)));
        sellCondition.ifPresent(v -> checks.check("sell_condition",()->ConditionTree.validate(v)));
        if (usesPrimary()) checks.check("path",()->NBTPathReader.validate(path));
        inputs.forEach((name,input)->checks.check("inputs."+name+".path",()->NBTPathReader.validate(input.path())));
        lookup.entries().forEach((key,formula)->checks.expression("lookup."+key,formula));
        lookup.fallback().ifPresent(v -> checks.expression("lookup_default",v));
        return checks.errors();
    }
    @Override public DescriptionOptions descriptionOptions() { return descriptions; }
    @Override public List<Component> getDescription() {
        return descriptions.render(generatedDescription(), false, Map.of());
    }
    @Override public List<Component> generatedDescription() {
        List<Component> lines = new ArrayList<>();
        descriptionLine(lines, "NBT Reader Processor", ChatFormatting.GOLD);
        if (!priceMode.equals("add")) descriptionLine(lines, "Price mode: " + priceMode, ChatFormatting.YELLOW);
        // Put price and selling rules ahead of long component identifiers.
        if (condition.isPresent() || match.isPresent()) {
            descriptionLine(lines, "Price if: " + condition.map(ConditionTree::describe).orElseGet(() -> match.map(ValueMatcher::describe).orElse("")), ChatFormatting.YELLOW);
            descriptionLine(lines, "Match: " + PriceMode.describe(onMatch) + " / Else: " + PriceMode.describe(onNoMatch), ChatFormatting.YELLOW);
        } else if (!expression.isEmpty() && (!priceMode.equals("add") || !expression.equals("0"))) {
            descriptionLine(lines, "Price: " + expression, ChatFormatting.YELLOW);
        }
        if (lookup.active()) descriptionLine(lines, "Lookup: " + lookup.input() + " (" + lookup.entries().size() + " entries)", ChatFormatting.YELLOW);
        canSellExpression.ifPresent(rule -> descriptionLine(lines, "Sell if: " + rule, ChatFormatting.RED));
        if (sellCondition.isPresent() || sellMatch.isPresent() || !sellOnMatch || !sellOnNoMatch) {
            String rule = sellCondition.map(ConditionTree::describe).orElseGet(() -> sellMatch.or(() -> match).map(ValueMatcher::describe).orElse("none"));
            descriptionLine(lines, "Sell match: " + rule, ChatFormatting.RED);
            descriptionLine(lines, "Match: " + sellOnMatch + " / Else: " + sellOnNoMatch, ChatFormatting.RED);
        }
        if (!sellOnMissing) descriptionLine(lines, "Missing value: selling blocked", ChatFormatting.RED);
        if (usesPrimary() && !onMissing.isEmpty() && (!priceMode.equals("add") || !onMissing.equals("0"))) descriptionLine(lines, "Missing price: " + onMissing, ChatFormatting.GRAY);
        if (usesPrimary()) descriptionLine(lines, "Read: " + component + " / " + (path.isEmpty() ? legacyKey : path), ChatFormatting.GRAY);
        inputs.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e ->
            descriptionLine(lines, e.getKey() + " = " + e.getValue().describe(), ChatFormatting.GRAY));
        if (lines.size() > DESCRIPTION_MAX_LINES) {
            lines.subList(DESCRIPTION_MAX_LINES - 1, lines.size()).clear();
            lines.add(Component.literal("... see datapack for full rules").withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    private boolean usesPrimary() { return lookup.readPrimary() && (inputs.isEmpty() || !path.isEmpty() || !legacyKey.isEmpty() || match.isPresent() || sellMatch.isPresent()); }

    private Map<String, Tag> readInputs(ItemStack stack, BlockEntity block, Player player) {
        Map<String, Tag> values = new HashMap<>();
        Map<String, Tag> roots = new HashMap<>();
        Tag primary = null;
        if (usesPrimary()) {
            Tag root = ComponentReader.read(stack, component, block, player);
            roots.put(component, root);
            primary = path.isEmpty() && !legacyKey.isEmpty()
                ? (root instanceof net.minecraft.nbt.CompoundTag c ? c.get(legacyKey) : null)
                : NBTPathReader.read(root, path);
        }
        values.put("value", primary);
        for (var e : inputs.entrySet()) {
            String name = e.getKey();
            if (!name.matches("[A-Za-z_][A-Za-z0-9_]*") || List.of("value", "length", "count", "base_value", "current_value", "true", "false").contains(name) || name.endsWith("_length") || name.endsWith("_exists"))
                throw new IllegalArgumentException("Invalid or reserved input name: " + name);
            NamedInput input = e.getValue();
            String id = input.component();
            if (!roots.containsKey(id)) roots.put(id, ComponentReader.read(stack, id, block, player));
            Tag value = NBTPathReader.read(roots.get(id), input.path());
            if (value == null) value = input.fallback();
            values.put(name, value);
        }
        return values;
    }

    private Map<String, Double> variables(Map<String, Tag> values, ItemStack stack) {
        ListFunctions.Context vars = new ListFunctions.Context(ItemVariables.read(stack));
        vars.put("count", (double) stack.getCount());
        values.forEach((name, tag) -> {
            if (tag instanceof NumericTag n) vars.put(name, n.getAsDouble());
            if (tag instanceof net.minecraft.nbt.CollectionTag<?> list) {
                if (list.size() <= 4096) {
                    List<Object> entries = new ArrayList<>(list.size());
                    for (int i = 0; i < list.size(); i++) {
                        Tag entry = list.get(i);
                        if (entry instanceof NumericTag number) entries.add(number.getAsNumber());
                        else if (entry instanceof net.minecraft.nbt.StringTag text) entries.add(text.getAsString());
                        else entries.add(entry);
                    }
                    vars.putList(name, entries);
                }
            }
            Integer len = NBTPathReader.length(tag);
            if (len != null) vars.put(name.equals("value") ? "length" : name + "_length", len.doubleValue());
            vars.put(name + "_exists", tag == null ? 0.0 : 1.0);
        });
        return vars;
    }

    private boolean hasSellingRule() {
        return sellCondition.isPresent() || sellMatch.isPresent() || canSellExpression.isPresent()
            || !sellOnMatch || !sellOnNoMatch || !sellOnMissing;
    }

    @Override
    public boolean canSell(ItemStack itemStack, BlockEntity blockEntity, Player player) {
        // Old datapacks do not need another component lookup.
        if (!hasSellingRule()) return true;
        try {
            Map<String, Tag> values = readInputs(itemStack, blockEntity, player);
            Tag value = values.get("value");
            Optional<ValueMatcher> rule = sellMatch.isPresent() ? sellMatch : match;
            if (sellCondition.isPresent()) {
                boolean matched = ConditionTree.test(sellCondition.get(), values);
                if (!(matched ? sellOnMatch : sellOnNoMatch)) return false;
            } else {
                if (usesPrimary() && value == null && !(rule.isPresent() && rule.get().checksExistence())) return sellOnMissing;
                if (rule.isPresent() && !(rule.get().matches(value) ? sellOnMatch : sellOnNoMatch)) return false;
            }
            if (canSellExpression.isPresent()) {
                if (usesPrimary() && value == null && inputs.isEmpty()) return sellOnMissing;
                return MathEvaluator.evaluateCondition(canSellExpression.get(), variables(values, itemStack));
            }
            return true;
        } catch (RuntimeException e) {
            if (sellWarned.compareAndSet(false, true)) {
                LogUtils.getLogger().warn("[NBT Reader] Invalid selling rule for {} / {}: {} (further warnings suppressed)", component, path, e.getMessage());
            }
            // An explicit restriction that cannot be evaluated must not silently allow a sale.
            return false;
        }
    }

    @Override
    public int addValue(int baseValue, int currentValue, ItemStack itemStack, BlockEntity blockEntity, Player player) {
        try {
            Map<String, Tag> values = readInputs(itemStack, blockEntity, player);
            Tag value = values.get("value");
            String formula;
            if (condition.isPresent()) {
                formula = ConditionTree.test(condition.get(), values) ? onMatch : onNoMatch;
            } else if (match.isPresent() && match.get().checksExistence()) {
                formula = match.get().matches(value) ? onMatch : onNoMatch;
            } else if (usesPrimary() && value == null) {
                formula = onMissing;
            } else if (match.isPresent()) {
                formula = match.get().matches(value) ? onMatch : onNoMatch;
            } else {
                formula = expression;
            }
            Map<String, Double> variables = variables(values, itemStack);
            variables.put("base_value", (double) baseValue);
            variables.put("current_value", (double) currentValue);
            if (value == null) variables.put("value", 0.0);
            if (lookup.active()) {
                Tag selected = values.get(lookup.input());
                Object key = selected instanceof net.minecraft.nbt.StringTag text ? text.getAsString()
                    : selected instanceof NumericTag n ? (selected.getId() == Tag.TAG_LONG ? (Object) Long.valueOf(n.getAsLong()) : Double.valueOf(n.getAsDouble()))
                    : selected == null ? variables.get(lookup.input()) : selected.toString();
                // Byte 0/1 may represent booleans; prefer an explicitly configured numeric key.
                if (selected instanceof net.minecraft.nbt.ByteTag b && (b.getAsByte() == 0 || b.getAsByte() == 1)
                    && !lookup.entries().containsKey(Byte.toString(b.getAsByte()))) key = b.getAsByte() == 1 ? "true" : "false";
                if (values.containsKey(lookup.input()) && selected == null) key = null;
                formula = lookup.select(key, formula);
            }
            if (formula.isEmpty()) return 0;
            return PriceMode.adjustment(priceMode, MathEvaluator.evaluate(formula, variables), currentValue);
        } catch (RuntimeException e) {
            if (warned.compareAndSet(false, true)) {
                LogUtils.getLogger().warn("[NBT Reader] {} / {}: {} (further warnings suppressed for this rule)", component, path, e.getMessage());
            }
            return 0;
        }
    }
    @Override public Map<String, Object> descriptionValues(ItemStack stack, Player player) {
        Map<String, Tag> tags = readInputs(stack, null, player);
        Map<String, Object> out = new HashMap<>(variables(tags, stack));
        tags.forEach((name, tag) -> {
            if (tag instanceof net.minecraft.nbt.StringTag text) out.put(name, text.getAsString());
            else if (tag != null && !(tag instanceof NumericTag)) out.put(name, tag.toString());
        });
        return out;
    }
}
