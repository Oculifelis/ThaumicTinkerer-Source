package com.thaumaturgictinkerer;

import com.leclowndu93150.thaumaturge.compat.curio.ThaumaturgeCuriosCompat;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/**
 * TT's baubles (the talismans and the cat amulet) go in Curios slots through Thaumaturge's Curios compat; the slot tags
 * are data ({@code data/curios/tags/item}). Without Curios they keep working from the inventory, as before.
 */
public final class TTCurios {
    private TTCurios() {
    }

    /** What the player wears in Curios slots; empty without Curios. */
    public static List<ItemStack> worn(Player player) {
        return ModList.get().isLoaded("curios") ? ThaumaturgeCuriosCompat.equippedCurios(player) : List.of();
    }
}
