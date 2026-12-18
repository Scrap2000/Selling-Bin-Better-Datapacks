package net.mcreator.sellingbinbetterdatapacks;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.sellingbin.processors.AbstractProcessor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.registries.DeferredHolder;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class EffectProcessor extends AbstractProcessor implements DescribedProcessor {
    private static final Codec<EffectRules.Rule> RULE_CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.STRING.fieldOf("effect").forGetter(EffectRules.Rule::id),
        Codec.INT.optionalFieldOf("min_level", 1).forGetter(EffectRules.Rule::minLevel),
        Codec.INT.optionalFieldOf("max_level", Integer.MAX_VALUE).forGetter(EffectRules.Rule::maxLevel),
        Codec.INT.optionalFieldOf("min_duration", 0).forGetter(EffectRules.Rule::minDuration),
        Codec.INT.optionalFieldOf("max_duration", -1).forGetter(EffectRules.Rule::maxDuration)
    ).apply(i, EffectRules.Rule::new));
    private final String effect, mode, aggregation, onMatch, onNoMatch;
    private final int minLevel, maxLevel, minDuration, maxDuration;
    private final List<EffectRules.Rule> effects, rules;
    private final boolean sellOnMatch, sellOnNoMatch;
    private final Optional<String> canSell;
    private String priceMode = "add";
    private DescriptionOptions descriptions = DescriptionOptions.DEFAULT;
    private final AtomicBoolean warned = new AtomicBoolean();
    public EffectProcessor() { this("*", 1, Integer.MAX_VALUE, 0, -1, List.of(), "all", "first", "", "", true, true, Optional.empty()); }
    public EffectProcessor(String effect, int minLevel, int maxLevel, int minDuration, int maxDuration,
                           List<EffectRules.Rule> effects, String mode, String aggregation, String onMatch,
                           String onNoMatch, boolean sellOnMatch, boolean sellOnNoMatch, Optional<String> canSell) {
        this.effect = effect; this.minLevel = minLevel; this.maxLevel = maxLevel;
        this.minDuration = minDuration; this.maxDuration = maxDuration;
        this.effects = List.copyOf(effects); this.mode = mode; this.aggregation = aggregation;
        this.onMatch = onMatch; this.onNoMatch = onNoMatch;
        this.sellOnMatch = sellOnMatch; this.sellOnNoMatch = sellOnNoMatch; this.canSell = canSell;
        this.rules = effects.isEmpty() ? List.of(new EffectRules.Rule(effect, minLevel, maxLevel, minDuration, maxDuration)) : this.effects;
    }
    private static final MapCodec<EffectProcessor> BASE_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.STRING.optionalFieldOf("effect", "*").forGetter(p -> p.effect),
        Codec.INT.optionalFieldOf("min_level", 1).forGetter(p -> p.minLevel),
        Codec.INT.optionalFieldOf("max_level", Integer.MAX_VALUE).forGetter(p -> p.maxLevel),
        Codec.INT.optionalFieldOf("min_duration", 0).forGetter(p -> p.minDuration),
        Codec.INT.optionalFieldOf("max_duration", -1).forGetter(p -> p.maxDuration),
        RULE_CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(p -> p.effects),
        Codec.STRING.optionalFieldOf("match_mode", "all").forGetter(p -> p.mode),
        Codec.STRING.optionalFieldOf("aggregation", "first").forGetter(p -> p.aggregation),
        Codec.STRING.optionalFieldOf("on_match", "").forGetter(p -> p.onMatch),
        Codec.STRING.optionalFieldOf("on_no_match", "").forGetter(p -> p.onNoMatch),
        Codec.BOOL.optionalFieldOf("can_sell_on_match", true).forGetter(p -> p.sellOnMatch),
        Codec.BOOL.optionalFieldOf("can_sell_on_no_match", true).forGetter(p -> p.sellOnNoMatch),
        Codec.STRING.optionalFieldOf("can_sell").forGetter(p -> p.canSell)
    ).apply(i, EffectProcessor::new));
    public static final MapCodec<EffectProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        BASE_CODEC.forGetter(p -> p),
        Codec.STRING.optionalFieldOf("mode", "add").forGetter(p -> p.priceMode),
        DescriptionOptions.CODEC.forGetter(p -> p.descriptions)
    ).apply(i, (p, mode, descriptions) -> { p.priceMode = mode; p.descriptions = descriptions; return p; }));
    @Override public MapCodec<? extends AbstractProcessor> codec() { return CODEC; }
    @Override public DeferredHolder<AbstractProcessor, AbstractProcessor> getRegistryHolder() { return ProcessorRegistry.EFFECT; }
    @Override public boolean showDescriptionOnEmi() { return true; }
    @Override public List<String> configurationErrors() {
        ConfigChecks checks=new ConfigChecks();
        checks.priceMode(priceMode);
        checks.selection(mode,aggregation);
        for (var rule:rules) checks.check("requirement "+rule.id(),rule::validate);
        checks.expression("on_match",onMatch); checks.expression("on_no_match",onNoMatch);
        canSell.ifPresent(v -> checks.condition("can_sell",v));
        return checks.errors();
    }
    @Override public DescriptionOptions descriptionOptions() { return descriptions; }
    @Override public List<Component> getDescription() {
        return descriptions.render(generatedDescription(), false, Map.of());
    }
    @Override public List<Component> generatedDescription() {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Effect Processor").withStyle(ChatFormatting.GOLD));
        if (!priceMode.equals("add")) lines.add(Component.literal("Price mode: " + priceMode).withStyle(ChatFormatting.YELLOW));
        lines.add(Component.literal("Match: " + mode + " / " + aggregation).withStyle(ChatFormatting.GRAY));
        for (var r : rules) {
            lines.add(Component.literal(r.id()).withStyle(ChatFormatting.AQUA));
            String level = r.minLevel() + "–" + (r.maxLevel() == Integer.MAX_VALUE ? "any" : r.maxLevel());
            String duration = r.minDuration() + "–" + (r.maxDuration() == -1 ? "unlimited" : r.maxDuration());
            lines.add(Component.literal("Level: " + level + "; ticks: " + duration).withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.literal("Match price: " + PriceMode.describe(onMatch)).withStyle(ChatFormatting.YELLOW));
        lines.add(Component.literal("Otherwise: " + PriceMode.describe(onNoMatch)).withStyle(ChatFormatting.YELLOW));
        if (!sellOnMatch || !sellOnNoMatch) lines.add(Component.literal("Sell: match " + sellOnMatch + ", else " + sellOnNoMatch).withStyle(ChatFormatting.RED));
        canSell.ifPresent(s -> lines.add(Component.literal("Sell if: " + s).withStyle(ChatFormatting.RED)));
        return lines;
    }
    private static EffectRules.Effect read(MobEffectInstance e, double probability) {
        return new EffectRules.Effect(BuiltInRegistries.MOB_EFFECT.getKey(e.getEffect().value()).toString(),
            e.getDuration(), e.getAmplifier(), e.isAmbient(), e.isVisible(), e.showIcon(), probability);
    }
    private EffectRules.Result evaluate(ItemStack stack) {
        List<EffectRules.Effect> found = new ArrayList<>();
        var potion = stack.get(DataComponents.POTION_CONTENTS);
        if (potion != null) for (var e : potion.getAllEffects()) found.add(read(e, 1));
        var stew = stack.get(DataComponents.SUSPICIOUS_STEW_EFFECTS);
        if (stew != null) for (var e : stew.effects()) found.add(read(e.createEffectInstance(), 1));
        var food = stack.get(DataComponents.FOOD);
        if (food != null) for (var e : food.effects()) found.add(read(e.effect(), e.probability()));
        return EffectRules.match(rules, found, mode);
    }
    private void warn(RuntimeException ex) {
        if (warned.compareAndSet(false, true)) LogUtils.getLogger().warn("[Effect Processor] Invalid rule: {} (further warnings suppressed)", ex.getMessage());
    }
    @Override public boolean canSell(ItemStack stack, BlockEntity block, Player player) {
        if (sellOnMatch && sellOnNoMatch && canSell.isEmpty()) return true;
        try {
            var result = evaluate(stack);
            if (!(result.matched() ? sellOnMatch : sellOnNoMatch)) return false;
            if (canSell.isEmpty()) return true;
            // A condition must hold for every selected effect; no-match uses zero effect variables.
            if (!result.matched() || result.selected().isEmpty()) return MathEvaluator.evaluateCondition(canSell.get(), ItemVariables.merge(ItemVariables.read(stack), EffectRules.vars(null, result, stack.getCount())));
            for (var e : result.selected()) if (!MathEvaluator.evaluateCondition(canSell.get(), ItemVariables.merge(ItemVariables.read(stack), EffectRules.vars(e, result, stack.getCount())))) return false;
            return true;
        } catch (RuntimeException ex) { warn(ex); return false; }
    }
    @Override public int addValue(int base, int current, ItemStack stack, BlockEntity block, Player player) {
        try {
            var result = evaluate(stack);
            if ((result.matched() ? onMatch : onNoMatch).isEmpty()) return 0;
            double value = EffectRules.price(result, onMatch, onNoMatch, aggregation, base, current, stack.getCount(), ItemVariables.read(stack));
            return PriceMode.adjustment(priceMode, value, current);
        } catch (RuntimeException ex) { warn(ex); return 0; }
    }
    @Override public Map<String, Object> descriptionValues(ItemStack stack, Player player) {
        var result = evaluate(stack);
        var first = result.matched() && !result.selected().isEmpty() ? result.selected().get(0) : null;
        Map<String, Object> out = new HashMap<>(ItemVariables.merge(ItemVariables.read(stack), EffectRules.vars(first, result, stack.getCount())));
        out.put("matched", result.matched() ? "Yes" : "No");
        if (first != null) out.put("effect", first.id());
        return out;
    }
}
