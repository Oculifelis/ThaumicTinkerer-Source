package com.thaumaturgictinkerer.kami;

import com.thaumaturgictinkerer.TTKRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Growth counter of a Root Crystal: 2400 ticks (two minutes) on bedrock, as in Kamitesque. */
public class RootCrystalBlockEntity extends BlockEntity {
    public static final int GROW_TICKS = 2400;
    private int progress;

    public RootCrystalBlockEntity(BlockPos pos, BlockState state) {
        super(TTKRegistry.ROOT_CRYSTAL_BE.get(), pos, state);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, RootCrystalBlockEntity be) {
        BlockPos support = pos.relative(state.getValue(AmethystClusterBlock.FACING).getOpposite());
        if (!level.getBlockState(support).is(Blocks.BEDROCK)) {
            return;
        }
        if (++be.progress >= GROW_TICKS) {
            level.setBlockAndUpdate(pos, TTKRegistry.RAW_BEDROCK.get().defaultBlockState());
            level.scheduleTick(pos, TTKRegistry.RAW_BEDROCK.get(), RawBedrockBlock.HARDEN_TICKS);
        } else if (be.progress % 100 == 0) {
            be.setChanged();
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        progress = input.getIntOr("progress", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("progress", progress);
    }
}
