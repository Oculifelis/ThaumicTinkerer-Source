package com.thaumaturgictinkerer.compat;

import net.minecraft.world.item.ItemStack;

public final class ModernFoundryIchorium {
    static int parts(ItemStack stack) {
        if (!(stack.getItem() instanceof modernmods.modernfoundry.library.tools.item.IModifiable)) return 0;
        return parts(modernmods.modernfoundry.library.tools.nbt.ToolStack.from(stack));
    }

    public static int parts(modernmods.modernfoundry.library.tools.nbt.IToolStackView tool) {
        int count = 0;
        for (var material : tool.getMaterials()) if (material.getId().toString().equals("thaumaturgictinkerer:ichorium")) count++;
        return count;
    }
    private ModernFoundryIchorium() {}
}
