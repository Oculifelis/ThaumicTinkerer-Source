package com.thaumaturgictinkerer.compat.cc;

import com.leclowndu93150.thaumaturge.content.research.decon.BlockEntityDeconstructionTable;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** The few calls that differ between Minecraft versions. */
final class DevicePeripheralsCompat {
    private DevicePeripheralsCompat() {
    }

    static boolean hasItem(BlockEntityDeconstructionTable table) {
        return !table.items().getResource(BlockEntityDeconstructionTable.SLOT_INPUT).isEmpty();
    }

    static <T> @Nullable String key(Level level, ResourceKey<Registry<T>> registry, @Nullable T value) {
        if (value == null) return null;
        return level.registryAccess().lookup(registry).map(r -> r.getKey(value)).map(Object::toString).orElse(null);
    }
}
