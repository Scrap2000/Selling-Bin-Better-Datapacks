package net.mcreator.sellingbinbetterdatapacks;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.sellingbin.processors.AbstractProcessor;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.registries.DeferredHolder;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class DurabilityProcessor extends AbstractProcessor implements DescribedProcessor {
    private final String expression, onMissing;
    private final Optional<String> canSell;
    private final boolean sellOnMissing;
    private String priceMode = "add";
    private DescriptionOptions descriptions = DescriptionOptions.DEFAULT;
    private final AtomicBoolean warned = new AtomicBoolean();
    public DurabilityProcessor() { this("", "", Optional.empty(), true); }
    public DurabilityProcessor(String expression, String onMissing, Optional<String> canSell, boolean sellOnMissing) {
        this.expression = expression; this.onMissing = onMissing; this.canSell = canSell; this.sellOnMissing = sellOnMissing;
    }
    private static final MapCodec<DurabilityProcessor> BASE_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.STRING.optionalFieldOf("expression", "").forGetter(p -> p.expression),
        Codec.STRING.optionalFieldOf("on_missing", "").forGetter(p -> p.onMissing),
        Codec.STRING.optionalFieldOf("can_sell").forGetter(p -> p.canSell),
        Codec.BOOL.optionalFieldOf("can_sell_on_missing", true).forGetter(p -> p.sellOnMissing)
    ).apply(i, DurabilityProcessor::new));
    public static final MapCodec<DurabilityProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        BASE_CODEC.forGetter(p -> p),
        Codec.STRING.optionalFieldOf("mode", "add").forGetter(p -> p.priceMode),
        DescriptionOptions.CODEC.forGetter(p -> p.descriptions)
    ).apply(i, (p, mode, descriptions) -> { p.priceMode = mode; p.descriptions = descriptions; return p; }));
    @Override public MapCodec<? extends AbstractProcessor> codec() { return CODEC; }
    @Override public DeferredHolder<AbstractProcessor, AbstractProcessor> getRegistryHolder() { return ProcessorRegistry.DURABILITY; }
    @Override public boolean showDescriptionOnEmi() { return true; }
    @Override public List<String> configurationErrors() {
        ConfigChecks checks=new ConfigChecks();
        checks.priceMode(priceMode);
        checks.expression("expression",expression); checks.expression("on_missing",onMissing);
        canSell.ifPresent(v -> checks.condition("can_sell",v));
        return checks.errors();
    }
    @Override public DescriptionOptions descriptionOptions() { return descriptions; }
    @Override public List<Component> getDescription() {
        return descriptions.render(generatedDescription(), false, Map.of());
    }
    @Override public List<Component> generatedDescription() {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Durability Processor").withStyle(ChatFormatting.GOLD));
        if (!priceMode.equals("add")) lines.add(Component.literal("Price mode: " + priceMode).withStyle(ChatFormatting.YELLOW));
        lines.add(Component.literal("Price: " + PriceMode.describe(expression)).withStyle(ChatFormatting.YELLOW));
        canSell.ifPresent(s -> lines.add(Component.literal("Sell if: " + s).withStyle(ChatFormatting.RED)));
        if (!onMissing.isEmpty() && (!priceMode.equals("add") || !onMissing.equals("0"))) lines.add(Component.literal("No durability: " + onMissing).withStyle(ChatFormatting.GRAY));
        if (!sellOnMissing) lines.add(Component.literal("Items without durability cannot sell").withStyle(ChatFormatting.RED));
        return lines;
    }
    private static Map<String, Double> vars(ItemStack stack) {
        return ItemVariables.read(stack);
    }
    private void warn(RuntimeException e) {
        if (warned.compareAndSet(false, true)) LogUtils.getLogger().warn("[Durability Processor] Invalid rule: {} (further warnings suppressed)", e.getMessage());
    }
    @Override public boolean canSell(ItemStack stack, BlockEntity block, Player player) {
        try {
            var v = vars(stack);
            if (v.get("is_damageable") == 0d) return sellOnMissing;
            return canSell.isEmpty() || MathEvaluator.evaluateCondition(canSell.get(), v);
        } catch (RuntimeException e) { warn(e); return false; }
    }
    @Override public int addValue(int base, int current, ItemStack stack, BlockEntity block, Player player) {
        try {
            var v = vars(stack);
            v.put("base_value", (double)base); v.put("current_value", (double)current);
            String formula = v.get("is_damageable") == 0d ? onMissing : expression;
            if (formula.isEmpty()) return 0;
            return PriceMode.adjustment(priceMode, MathEvaluator.evaluate(formula, v), current);
        } catch (RuntimeException e) { warn(e); return 0; }
    }
    @Override public Map<String, Object> descriptionValues(ItemStack stack, Player player) {
        return new HashMap<>(vars(stack));
    }
}
