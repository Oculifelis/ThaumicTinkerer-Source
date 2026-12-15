package com.thaumaturgictinkerer.compat;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.thaumaturgictinkerer.TTDataMaps;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.crops.InfusedSeedsItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** One row of JEI harvest outputs. All rows for an aspect use the same probability denominator. */
public record CropHarvest(ItemStack seeds, List<ItemStack> loot, List<Integer> weights, long totalWeight) {
    private static final int SLOTS = 5;

    public static List<CropHarvest> pages(Level level, Holder.Reference<IAspect> aspect, List<TTDataMaps.CropLoot> loot) {
        ItemStack seeds = InfusedSeedsItem.write(new ItemStack(TTKRegistry.INFUSED_SEEDS.get()), aspect.key().identifier(), Map.of());
        List<ItemStack> stacks = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        for (TTDataMaps.CropLoot entry : loot) {
            ItemStack stack = entry.stack(level);
            if (!stack.isEmpty()) {
                stacks.add(stack);
                weights.add(entry.weight());
            }
        }
        long totalWeight = loot.stream().mapToLong(TTDataMaps.CropLoot::weight).sum();
        List<CropHarvest> pages = new ArrayList<>();
        for (int start = 0; start < stacks.size(); start += SLOTS) {
            int end = Math.min(start + SLOTS, stacks.size());
            pages.add(new CropHarvest(seeds, List.copyOf(stacks.subList(start, end)),
                    List.copyOf(weights.subList(start, end)), totalWeight));
        }
        return pages;
    }
}
