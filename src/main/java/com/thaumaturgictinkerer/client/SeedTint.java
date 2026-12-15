package com.thaumaturgictinkerer.client;

import com.mojang.serialization.MapCodec;
import com.thaumaturgictinkerer.crops.CropGenes;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public record SeedTint() implements ItemTintSource {
    public static final MapCodec<SeedTint> CODEC = MapCodec.unit(new SeedTint());

    @Override
    public int calculate(ItemStack stack, ClientLevel level, LivingEntity owner) {
        return CropGenes.seedColor(level != null ? level : net.minecraft.client.Minecraft.getInstance().level, stack);
    }

    @Override
    public MapCodec<SeedTint> type() {
        return CODEC;
    }
}
