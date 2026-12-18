package net.mcreator.sellingbinbetterdatapacks;
import com.wdiscute.sellingbin.SellingBin;
import com.wdiscute.sellingbin.processors.AbstractProcessor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
public class ProcessorRegistry {
    public static final String MOD_ID = "selling_bin_better_datapacks";
    public static final DeferredRegister<AbstractProcessor> PROCESSORS = DeferredRegister.create(SellingBin.SELLING_BIN_REGISTRY, MOD_ID);
    public static final DeferredHolder<AbstractProcessor, AbstractProcessor> NBT_READER = PROCESSORS.register("nbt_reader_processor", () -> new NBTReaderProcessor());
    public static final DeferredHolder<AbstractProcessor, AbstractProcessor> EFFECT = PROCESSORS.register("effect_processor", () -> new EffectProcessor());
    public static final DeferredHolder<AbstractProcessor, AbstractProcessor> ENCHANTMENT = PROCESSORS.register("enchantment_processor", () -> new EnchantmentProcessor());
    public static final DeferredHolder<AbstractProcessor, AbstractProcessor> DURABILITY = PROCESSORS.register("durability_processor", () -> new DurabilityProcessor());
    public static void register(IEventBus eventBus) { PROCESSORS.register(eventBus); }
}
