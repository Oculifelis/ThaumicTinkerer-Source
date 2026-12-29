package com.thaumaturgictinkerer.kami;

import com.leclowndu93150.thaumaturge.api.infusion.InfusionCraftedEvent;
import com.leclowndu93150.thaumaturge.content.casters.FocusPouchItem;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

public final class KamiInfusions {
    private KamiInfusions() {
    }

    public static void onCrafted(InfusionCraftedEvent event) {
        preserveContents(event.getCatalyst(), event.getResult());
    }

    public static void preserveContents(ItemStack catalyst, ItemStack result) {
        if (catalyst.getItem() instanceof FocusPouchItem && result.getItem() instanceof IchorPouchItem) {
            var foci = FocusPouchItem.getInventory(catalyst);
            if (foci.stream().anyMatch(stack -> !stack.isEmpty())) {
                result.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(foci));
            }
        } else if (catalyst.getItem() instanceof BlockTalismanItem && result.getItem() instanceof PlacementMirrorItem) {
            var stock = new LinkedHashMap<>(BlockTalismanItem.reserves(catalyst));
            var selected = BlockTalismanItem.bound(catalyst);
            if (selected != null) {
                stock.put(selected, BlockTalismanItem.stored(catalyst));
                result.set(KamiGear.BOUND_BLOCK.get(), selected);
            }
            stock.values().removeIf(count -> count <= 0);
            if (!stock.isEmpty()) {
                result.set(KamiGear.PALETTE.get(), Map.copyOf(stock));
            }
        }
    }
}
