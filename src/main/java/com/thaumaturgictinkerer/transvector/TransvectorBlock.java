package com.thaumaturgictinkerer.transvector;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Transvector Interface: a plain block whose block entity forwards capabilities to the block it is bound to. */
public class TransvectorBlock extends Block implements EntityBlock {
    public static final MapCodec<TransvectorBlock> CODEC = simpleCodec(TransvectorBlock::new);

    public TransvectorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new InterfaceBlockEntity(pos, state);
    }
}
