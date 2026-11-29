package com.thaumaturgictinkerer.compat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Every stack a player carries: main inventory, armour and offhand. */
public final class Inv {
    private Inv() {
    }

    public static List<ItemStack> all(Inventory inventory) {
        List<ItemStack> out = new ArrayList<>(inventory.getContainerSize());
        out.addAll(inventory.items);
        out.addAll(inventory.armor);
        out.addAll(inventory.offhand);
        return out;
    }
}
