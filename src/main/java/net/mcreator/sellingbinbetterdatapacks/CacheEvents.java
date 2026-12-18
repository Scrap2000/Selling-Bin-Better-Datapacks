package net.mcreator.sellingbinbetterdatapacks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
@EventBusSubscriber(modid="selling_bin_better_datapacks")
public final class CacheEvents {
    private CacheEvents() {}
    @SubscribeEvent public static void reload(AddReloadListenerEvent event) { clear(); }
    static void clear() {
        MathEvaluator.EXPRESSIONS.clear(); MathEvaluator.CONDITIONS.clear();
        NBTPathReader.PATHS.clear(); ValueMatcher.REGEX.clear(); ConditionTree.TREES.clear();
    }
    static java.util.List<String> stats() {
        return java.util.List.of("Parsed expressions: "+MathEvaluator.EXPRESSIONS.stats(),
            "Parsed conditions: "+MathEvaluator.CONDITIONS.stats(), "NBT paths: "+NBTPathReader.PATHS.stats(),
            "Regex patterns: "+ValueMatcher.REGEX.stats(), "Condition trees: "+ConditionTree.TREES.stats());
    }
}
