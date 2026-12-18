package net.mcreator.sellingbinbetterdatapacks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import java.util.*;
public final class ItemVariables {
    private ItemVariables() {}
    public static Map<String,Double> read(ItemStack stack) {
        var v = DurabilityRules.vars(stack.getDamageValue(), stack.getMaxDamage(), stack.isDamageableItem(), stack.getCount());
        v.put("max_stack_size", (double)stack.getMaxStackSize());
        Map<String,Integer> levels = new HashMap<>();
        for (var component : List.of(DataComponents.ENCHANTMENTS, DataComponents.STORED_ENCHANTMENTS)) {
            for (var e : stack.getOrDefault(component, ItemEnchantments.EMPTY).entrySet())
                e.getKey().unwrapKey().ifPresent(k -> levels.merge(k.location().toString(), e.getIntValue(), Math::max));
        }
        v.put("enchantment_count", (double)levels.size());
        v.put("total_enchantment_level", (double)levels.values().stream().mapToLong(Integer::longValue).sum());
        v.put("is_enchanted", levels.isEmpty()?0d:1d);
        int effects = 0;
        var potion = stack.get(DataComponents.POTION_CONTENTS);
        if (potion != null) for (var e : potion.getAllEffects()) effects++;
        var stew = stack.get(DataComponents.SUSPICIOUS_STEW_EFFECTS);
        if (stew != null) effects += stew.effects().size();
        var food = stack.get(DataComponents.FOOD);
        if (food != null) effects += food.effects().size();
        v.put("effect_count", (double)effects);
        v.put("is_unbreakable", stack.has(DataComponents.UNBREAKABLE)?1d:0d);
        v.put("has_custom_name", stack.has(DataComponents.CUSTOM_NAME)?1d:0d);
        v.put("component_count", (double)stack.getComponents().size());
        v.put("rarity", (double)stack.getRarity().ordinal());
        return v;
    }
    public static Map<String,Double> merge(Map<String,Double> shared, Map<String,Double> specific) {
        Map<String,Double> result = new HashMap<>(shared); result.putAll(specific); return result;
    }
}
