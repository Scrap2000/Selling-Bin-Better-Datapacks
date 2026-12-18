package net.mcreator.sellingbinbetterdatapacks;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import java.util.*;

/** Shared description configuration. All fields are optional. */
public record DescriptionOptions(List<String> description, Optional<List<String>> itemDescription,
                                 boolean showGenerated, boolean showStatus) {
    public static final DescriptionOptions DEFAULT = new DescriptionOptions(List.of(), Optional.empty(), true, true);
    public static final MapCodec<DescriptionOptions> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.STRING.listOf().optionalFieldOf("description", List.of()).forGetter(DescriptionOptions::description),
        Codec.STRING.listOf().optionalFieldOf("item_description").forGetter(DescriptionOptions::itemDescription),
        Codec.BOOL.optionalFieldOf("show_generated_description", true).forGetter(DescriptionOptions::showGenerated),
        Codec.BOOL.optionalFieldOf("show_selling_status", true).forGetter(DescriptionOptions::showStatus)
    ).apply(i, DescriptionOptions::new));

    public boolean hasLiveText() { return !itemDescription.orElse(description).isEmpty(); }
    public List<Component> render(List<Component> generated, boolean item, Map<String, ?> values) {
        List<Component> out = new ArrayList<>();
        if (showGenerated) out.addAll(generated);
        // Preserve the title for Selling Bin's JEI tooltip detection, even with custom-only text.
        else if (!generated.isEmpty()) out.add(generated.get(0));
        for (String line : item ? itemDescription.orElse(description) : description) {
            if (line.startsWith("translate:")) {
                Component translated = Component.translatable(line.substring(10));
                out.add(item ? formatted(PlaceholderText.expand(translated.getString(), values)) : translated);
            } else {
                out.add(formatted(item ? PlaceholderText.expand(line, values) : line));
            }
        }
        return out;
    }

    // Legacy Minecraft color/style codes in custom text; no client classes needed.
    private static Component formatted(String text) {
        MutableComponent result = Component.empty();
        Style style = Style.EMPTY;
        StringBuilder part = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if ((ch == '&' || ch == '\u00a7') && i + 1 < text.length()) {
                ChatFormatting code = ChatFormatting.getByCode(Character.toLowerCase(text.charAt(i + 1)));
                if (code != null && !(ch == '&' && i > 0 && text.charAt(i - 1) == '&')) {
                    if (!part.isEmpty()) { result.append(Component.literal(part.toString()).withStyle(style)); part.setLength(0); }
                    style = code == ChatFormatting.RESET ? Style.EMPTY : style.applyLegacyFormat(code);
                    i++; continue;
                }
            }
            part.append(ch);
        }
        if (!part.isEmpty()) result.append(Component.literal(part.toString()).withStyle(style));
        return result;
    }
}
