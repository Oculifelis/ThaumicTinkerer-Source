package com.thaumaturgictinkerer.kami;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Nichor (Kamitesque KT_ICHORFLAME): a Nitor twice the size, full light, shimmering and throwing small arcs.
 * The original drew it with a block-entity renderer; here it is a plain block whose look is its model plus
 * client particles, so it needs no ticking block entity.
 */
public class NichorBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(4, 4, 4, 12, 12, 12);

    public NichorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5;
        level.addParticle(ParticleTypes.END_ROD, x + random.nextGaussian() * 0.15, y + random.nextGaussian() * 0.15,
                z + random.nextGaussian() * 0.15, 0, 0.01, 0);
        if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, x + random.nextGaussian() * 0.4, y + random.nextGaussian() * 0.4,
                    z + random.nextGaussian() * 0.4, random.nextGaussian() * 0.1, random.nextGaussian() * 0.1, random.nextGaussian() * 0.1);
        }
    }
}
