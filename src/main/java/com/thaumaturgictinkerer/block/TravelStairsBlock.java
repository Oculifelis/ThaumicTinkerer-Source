package com.thaumaturgictinkerer.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Paving Stair of Travel (TT BlockTravelStairs): stairs of the travel paving stone, with its speed and jump step. */
public class TravelStairsBlock extends StairBlock {
    public TravelStairsBlock(BlockState base, Properties properties) {
        super(base, properties);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        super.stepOn(level, pos, state, entity);
        PavingSlabBlock.travel(level, entity);
    }
}
