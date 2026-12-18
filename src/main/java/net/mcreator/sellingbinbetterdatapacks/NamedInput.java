package net.mcreator.sellingbinbetterdatapacks;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import java.util.Optional;

public record NamedInput(String component, String path, Optional<Dynamic<?>> defaultValue) {
    public static final Codec<NamedInput> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.STRING.optionalFieldOf("component", "minecraft:custom_data").forGetter(NamedInput::component),
        Codec.STRING.optionalFieldOf("path", "").forGetter(NamedInput::path),
        Codec.PASSTHROUGH.optionalFieldOf("default").forGetter(NamedInput::defaultValue)
    ).apply(i, NamedInput::new));

    public Tag fallback() { return defaultValue.map(d -> d.convert(NbtOps.INSTANCE).getValue()).orElse(null); }
    public String describe() {
        return component + " / " + path + defaultValue.map(d -> " (default " + d.convert(JsonOps.INSTANCE).getValue() + ")").orElse("");
    }
}
