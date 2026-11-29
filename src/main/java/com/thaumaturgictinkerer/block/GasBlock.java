package com.thaumaturgictinkerer.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;

/**
 * Gaseous Illuminae / Tenebrae (TC4 BlockGas). An invisible air block that, while its spread level is above 0,
 * fills each empty neighbour with level - 1 and then settles to 0. A phial releases it at level 4, so the gas
 * reaches four blocks out. It counts as air, so anything placed into it replaces it, and it drops nothing.
 */
public class GasBlock extends AirBlock {
    public static final IntegerProperty SPREAD = IntegerProperty.create("spread", 0, 4);
    public static final int RELEASE_LEVEL = 4;
    private static final int SPREAD_DELAY = 10;

    private final int lightDampening;
    private final SimpleParticleType particle;

    public GasBlock(BlockBehaviour.Properties properties, int lightDampening, SimpleParticleType particle) {
        super(properties);
        this.lightDampening = lightDampening;
        this.particle = particle;
        registerDefaultState(stateDefinition.any().setValue(SPREAD, 0));
    }

    public static BlockBehaviour.Properties properties(BlockBehaviour.Properties p) {
        return p.replaceable().noCollission().noLootTable().air().randomTicks().pushReaction(PushReaction.DESTROY);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SPREAD);
    }

    @Override
    protected int getLightBlock(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        return lightDampening;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        return lightDampening == 0;
    }

    /** Puts gas at {@code pos} with the given spread level and schedules its spread. */
    public void release(Level level, BlockPos pos, int spread) {
        level.setBlock(pos, defaultBlockState().setValue(SPREAD, spread), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, this, SPREAD_DELAY);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        tick(state, level, pos, random);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int spread = state.getValue(SPREAD);
        if (spread == 0) {
            return;
        }
        for (Direction dir : Direction.values()) {
            BlockPos next = pos.relative(dir);
            BlockState there = level.getBlockState(next);
            if (there.isAir() && !there.is(this)) {
                release(level, next, spread - 1);
            }
        }
        level.setBlock(pos, state.setValue(SPREAD, 0), Block.UPDATE_CLIENTS);
        puff(level, pos);
    }

    /** The puff shown when gas spreads or is dissipated. */
    public void puff(ServerLevel level, BlockPos pos) {
        level.sendParticles(particle, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0.1, 0.1, 0.1, 0.01);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < 0.0075f) {
            level.addParticle(particle, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 0, -0.02 * Math.signum(lightDampening), 0);
        }
    }
}
