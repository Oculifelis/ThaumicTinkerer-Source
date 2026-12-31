package com.thaumaturgictinkerer.kami;

import com.thaumaturgictinkerer.TTKRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds nothing: it only gives a placed Nichor its renderer. */
public class NichorBlockEntity extends BlockEntity {
    public NichorBlockEntity(BlockPos pos, BlockState state) {
        super(TTKRegistry.NICHOR_BE.get(), pos, state);
    }
}
