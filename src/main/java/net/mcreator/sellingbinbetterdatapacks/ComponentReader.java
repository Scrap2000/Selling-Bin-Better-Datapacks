package net.mcreator.sellingbinbetterdatapacks;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.mojang.serialization.DynamicOps;

public final class ComponentReader {
    private ComponentReader() {}

    public static Tag read(ItemStack stack, String id, BlockEntity blockEntity, Player player) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null) throw new IllegalArgumentException("Invalid component ID: " + id);
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(key);
        if (type == null) return null;
        if (type == DataComponents.CUSTOM_DATA) {
            var data = stack.get(DataComponents.CUSTOM_DATA);
            return data == null ? null : data.copyTag();
        }
        DynamicOps<Tag> ops = NbtOps.INSTANCE;
        if (player != null) {
            ops = RegistryOps.create(NbtOps.INSTANCE, player.registryAccess());
        } else if (blockEntity != null && blockEntity.getLevel() != null) {
            ops = RegistryOps.create(NbtOps.INSTANCE, blockEntity.getLevel().registryAccess());
        }
        return encode(stack, type, ops);
    }

    private static <T> Tag encode(ItemStack stack, DataComponentType<T> type, DynamicOps<Tag> ops) {
        T value = stack.get(type);
        if (value == null || type.codec() == null) return null;
        var result = type.codec().encodeStart(ops, value);
        return result.result().orElseThrow(() -> new IllegalArgumentException("Component could not be serialized: " + result.error().map(e -> e.message()).orElse("unknown error")));
    }
}
