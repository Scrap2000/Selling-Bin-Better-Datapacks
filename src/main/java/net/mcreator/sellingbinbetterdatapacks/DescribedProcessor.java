package net.mcreator.sellingbinbetterdatapacks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public interface DescribedProcessor {
    default List<String> configurationErrors() { return List.of(); }
    DescriptionOptions descriptionOptions();
    List<Component> generatedDescription();
    Map<String, Object> descriptionValues(ItemStack stack, Player player);
    default List<Component> itemDescription(ItemStack stack, Player player, Map<String, Object> common) {
        Map<String, Object> values = new HashMap<>();
        if (descriptionOptions().hasLiveText()) {
            try { values.putAll(descriptionValues(stack, player)); } catch (RuntimeException ignored) { /* unavailable data */ }
            values.putAll(common);
        }
        return descriptionOptions().render(generatedDescription(), true, values);
    }
}
