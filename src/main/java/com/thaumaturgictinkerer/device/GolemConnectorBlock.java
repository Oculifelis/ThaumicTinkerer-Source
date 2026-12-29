package com.thaumaturgictinkerer.device;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Golem Connector (TT BlockGolemConnector): a ComputerCraft peripheral for one golem. Use a Transvector Connector on
 * this block, then on a golem within 30 blocks, to tie them. Registered only with CC: Tweaked installed.
 */
public class GolemConnectorBlock extends BaseEntityBlock {
    public static final MapCodec<GolemConnectorBlock> CODEC = simpleCodec(GolemConnectorBlock::new);

    public GolemConnectorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GolemConnectorBlockEntity(pos, state);
    }
}
