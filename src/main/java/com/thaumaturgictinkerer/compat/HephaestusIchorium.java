package com.thaumaturgictinkerer.compat;

import net.minecraft.world.item.ItemStack;

public final class HephaestusIchorium {
    public static int parts(ItemStack stack) {
        if (!com.titammods.hephaestus_tools.tools.nbt.ToolStack.isInitialized(stack)) return 0;
        int count = 0;
        for (var material : com.titammods.hephaestus_tools.tools.nbt.ToolStack.getMaterials(stack)) if (material.id().toString().equals("hephaestus_tools:ichorium")) count++;
        return count;
    }
    private HephaestusIchorium() {}
}
