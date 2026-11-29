package com.thaumaturgictinkerer.kami;

import com.leclowndu93150.thaumaturge.registry.TTSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Raw Bedrock: what a Root Crystal leaves behind. Unbreakable; two seconds later it hardens into bedrock. */
public class RawBedrockBlock extends Block {
    public static final int HARDEN_TICKS = 40;

    public RawBedrockBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.setBlockAndUpdate(pos, Blocks.BEDROCK.defaultBlockState());
        level.playSound(null, pos, TTSounds.CRYSTAL.get(), SoundSource.BLOCKS, 1f, 0.6f);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        tick(state, level, pos, random);
    }
}
