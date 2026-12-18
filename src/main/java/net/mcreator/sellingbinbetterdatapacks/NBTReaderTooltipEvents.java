package net.mcreator.sellingbinbetterdatapacks;

import com.mojang.datafixers.util.Either;
import com.wdiscute.sellingbin.bin.Currency;
import com.wdiscute.sellingbin.processors.AbstractProcessor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import com.wdiscute.sellingbin.registry.SBDataMaps;

@EventBusSubscriber(modid = "selling_bin_better_datapacks", value = Dist.CLIENT)
public final class NBTReaderTooltipEvents {
    private static final float ITEM_SCALE = 0.60f;
    private static final String SELLING_JEI_CLASS =
        "com.wdiscute.sellingbin.jei.SellingBinSellingJeiRecipe";
    private static final StackWalker WALKER = StackWalker.getInstance();

    // Same registration API as Selling Bin's own currency tooltip component.
    @SubscribeEvent
    public static void registerTooltipFactory(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(DescriptionTooltip.class, DescriptionRenderer::new);
    }

    @SubscribeEvent
    public static void gatherTooltip(RenderTooltipEvent.GatherComponents event) {
        // Selling Bin's [!] recipe description uses an empty ItemStack and text only.
        // Check its specific draw method rather than intercepting every JEI tooltip.
        if (event.getItemStack().isEmpty()) {
            boolean sellingJei = WALKER.walk(frames -> frames.anyMatch(frame ->
                frame.getClassName().equals(SELLING_JEI_CLASS) && frame.getMethodName().equals("draw")));
            if (!sellingJei) return;
            List<Component> lines = new ArrayList<>();
            for (var element : event.getTooltipElements()) {
                var text = element.left();
                if (text.isEmpty() || !(text.get() instanceof Component component)) return;
                lines.add(component);
            }
            if (lines.stream().noneMatch(line -> (line.getString().equals("NBT Reader Processor") || line.getString().equals("Effect Processor") || line.getString().equals("Enchantment Processor") || line.getString().equals("Durability Processor")))) return;
            event.getTooltipElements().clear();
            event.getTooltipElements().add(Either.right(new DescriptionTooltip(lines, true)));
            return;
        }

        if (!Screen.hasShiftDown()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        List<Component> lines = new ArrayList<>();
        var stack = event.getItemStack();
        var processors = Currency.getProcessors(stack, null, mc.player);
        boolean live = processors.stream().anyMatch(p -> p instanceof DescribedProcessor d && d.descriptionOptions().hasLiveText());
        // Mirror Selling Bin's sequential price calculation only for custom live descriptions.
        int base = live ? SBDataMaps.getOrDefault(stack, SBDataMaps.SELLING_BIN_VALUE, SBDataMaps.ItemValue.EMPTY).baseValue() : 0;
        int current = base;
        boolean allAllowed = !live || processors.stream().allMatch(p -> p.canSell(stack, null, mc.player));
        for (AbstractProcessor processor : processors) {
            int before = current;
            int adjustment = 0;
            if (live && allAllowed) {
                adjustment = processor.addValue(base, current, stack, null, mc.player);
                current += adjustment;
            }
            if (!(processor instanceof DescribedProcessor described)) continue;
            boolean allowed = processor.canSell(stack, null, mc.player);
            Map<String, Object> common = new HashMap<>();
            common.put("count", stack.getCount());
            common.put("can_sell", allowed ? "Yes" : "No");
            common.put("all_can_sell", allAllowed ? "Yes" : "No");
            common.put("base_value", base);
            if (allAllowed) {
                common.put("current_value", before);
                common.put("adjustment", adjustment);
                common.put("final_value", current);
            }
            lines.addAll(described.itemDescription(stack, mc.player, common));
            if (described.descriptionOptions().showStatus()) {
                String label = processor instanceof EffectProcessor ? "Effect rule: " : processor instanceof EnchantmentProcessor ? "Enchantment rule: " : processor instanceof DurabilityProcessor ? "Durability rule: " : "NBT rule: ";
                lines.add(Component.literal(label + (allowed ? "selling allowed" : "selling blocked"))
                    .withStyle(allowed ? ChatFormatting.GREEN : ChatFormatting.RED));
            }
        }
        if (!lines.isEmpty()) {
            event.getTooltipElements().add(Either.right(new DescriptionTooltip(lines, false)));
        }
    }

    @SubscribeEvent
    public static void centerJeiTooltip(RenderTooltipEvent.Pre event) {
        if (event.getComponents().size() != 1) return;
        if (!(event.getComponents().get(0) instanceof DescriptionRenderer renderer) || !renderer.centered) return;
        // Cancel only the [!] tooltip. Normal item and other recipe viewer tooltips remain untouched.
        event.setCanceled(true);
        GuiGraphics graphics = event.getGraphics();
        Font font = event.getFont();
        var pose = graphics.pose();
        pose.pushPose();
        try {
            // JEI may translate the pose to recipe-local coordinates before drawing.
            // Reset to screen GUI coordinates, then restore it after drawing.
            pose.last().pose().identity();
            pose.translate(0, 0, 500);
            int screenW = graphics.guiWidth();
            int screenH = graphics.guiHeight();
            int width = renderer.getWidth(font);
            int height = renderer.getHeight();
            float scale = Math.min(1f, Math.min(Math.max(1, screenW - 16) / (float) Math.max(1, width),
                Math.max(1, screenH - 16) / (float) Math.max(1, height)));
            pose.translate((screenW - width * scale) / 2f, (screenH - height * scale) / 2f, 0);
            pose.scale(scale, scale, 1f);
            // Draw the background in the same coordinate system as the text.
            graphics.fill(-4, -4, width + 4, height + 4, 0xF0100010);
            graphics.fill(-4, -4, width + 4, -3, 0xFF502080);
            graphics.fill(-4, height + 3, width + 4, height + 4, 0xFF502080);
            graphics.fill(-4, -3, -3, height + 3, 0xFF502080);
            graphics.fill(width + 3, -3, width + 4, height + 3, 0xFF502080);
            renderer.renderImage(font, 0, 0, graphics);
        } finally {
            pose.popPose();
        }
    }

    private record DescriptionTooltip(List<Component> lines, boolean centered) implements TooltipComponent {
        private DescriptionTooltip {
            lines = List.copyOf(lines);
        }
    }

    private static final class DescriptionRenderer implements ClientTooltipComponent {
        private final List<FormattedCharSequence> lines;
        private final boolean centered;
        private final float scale;
        private final int lineHeight;

        private DescriptionRenderer(DescriptionTooltip tooltip) {
            centered = tooltip.centered();
            scale = centered ? 1f : ITEM_SCALE;
            lineHeight = (int) Math.ceil(10 * scale);
            // Pixel wrapping accounts for Minecraft's variable-width font.
            Font font = Minecraft.getInstance().font;
            int availableWidth = Math.max(20, Minecraft.getInstance().getWindow().getGuiScaledWidth() - 16);
            int wrapWidth = Math.max(20, Math.min(220, (int) (availableWidth / scale)));
            List<FormattedCharSequence> wrapped = new ArrayList<>();
            for (Component line : tooltip.lines()) wrapped.addAll(font.split(line, wrapWidth));
            // Avoid extremely tall tooltips when several processors apply to the same item.
            int availableHeight = Minecraft.getInstance().getWindow().getGuiScaledHeight();
            int maxLines = Math.max(1, centered ? (availableHeight - 16) / lineHeight : (availableHeight / 2) / lineHeight);
            if (wrapped.size() > maxLines) {
                wrapped = new ArrayList<>(wrapped.subList(0, maxLines - 1));
                wrapped.add(Component.literal("... see datapack for full rules").withStyle(ChatFormatting.GRAY).getVisualOrderText());
            }
            lines = List.copyOf(wrapped);
        }

        @Override
        public int getWidth(Font font) {
            int width = lines.stream().mapToInt(font::width).max().orElse(0);
            return (int) Math.ceil(width * scale);
        }

        @Override
        public int getHeight() {
            return lines.size() * lineHeight + (centered ? 0 : 2);
        }

        @Override
        public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
            var pose = graphics.pose();
            pose.pushPose();
            try {
                pose.translate(x, y + (centered ? 0 : 2), 0);
                pose.scale(scale, scale, 1f);
                for (int i = 0; i < lines.size(); i++) {
                    graphics.drawString(font, lines.get(i), 0, Math.round(i * lineHeight / scale), 0xFFFFFFFF, true);
                }
            } finally {
                pose.popPose();
            }
        }
    }
}
