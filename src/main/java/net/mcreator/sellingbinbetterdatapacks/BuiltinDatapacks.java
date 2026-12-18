package net.mcreator.sellingbinbetterdatapacks;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/** Optional example and development packs; never enabled automatically. */
@EventBusSubscriber(modid = SellingBinBetterDatapacksMod.MODID)
public final class BuiltinDatapacks {
    private BuiltinDatapacks() {}

    private static final PackSource OPTIONAL_SOURCE = new PackSource() {
        @Override
        public Component decorate(Component name) {
            return name;
        }

        @Override
        public boolean shouldAddAutomatically() {
            return false;
        }
    };

    @SubscribeEvent
    public static void addPackFinders(AddPackFindersEvent event) {
        add(event, "food_spoilage", "Better datapacks - Food Spoilage (requires Food Spoilage mod)");
        add(event, "potion_pricing", "Better datapacks - Potion Pricing");
        add(event, "enchanted_equipment", "Better datapacks - Enchanted Equipment");
        add(event, "durability_pricing", "Better datapacks - Durability Pricing");
        add(event, "developer_tests", "Better datapacks - Developer Tests (V2.9)");
    }

    private static void add(AddPackFindersEvent event, String folder, String title) {
        event.addPackFinders(
            ResourceLocation.fromNamespaceAndPath(SellingBinBetterDatapacksMod.MODID,
                "built_in_datapacks/" + folder),
            PackType.SERVER_DATA,
            Component.literal(title),
            OPTIONAL_SOURCE,
            false,
            Pack.Position.TOP
        );
    }
}
