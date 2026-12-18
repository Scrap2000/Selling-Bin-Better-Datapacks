package net.mcreator.sellingbinbetterdatapacks;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
public record LookupOptions(Map<String,String> entries, String input, Optional<String> fallback, boolean readPrimary) {
    public static final LookupOptions DEFAULT = new LookupOptions(Map.of(), "value", Optional.empty(), true);
    public static final MapCodec<LookupOptions> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("lookup", Map.of()).forGetter(LookupOptions::entries),
        Codec.STRING.optionalFieldOf("lookup_input", "value").forGetter(LookupOptions::input),
        Codec.STRING.optionalFieldOf("lookup_default").forGetter(LookupOptions::fallback),
        Codec.BOOL.optionalFieldOf("read_primary", true).forGetter(LookupOptions::readPrimary)
    ).apply(i, LookupOptions::new));
    public boolean active() { return !entries.isEmpty() || fallback.isPresent(); }
    public String select(Object value, String otherwise) { return LookupKeys.select(entries, fallback, value, otherwise); }
}
