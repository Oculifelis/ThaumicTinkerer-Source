package com.thaumaturgictinkerer.item;

import com.thaumaturgictinkerer.block.NitorGasBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Bright Nitor (TT BRIGHT_NITOR): anywhere in the inventory, it lights the air around its carrier's head. */
public class BrightNitorItem extends Item {
    public BrightNitorItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        NitorGasBlock.place(level, BlockPos.containing(owner.getX(), owner.getY() + 1, owner.getZ()));
    }
}
