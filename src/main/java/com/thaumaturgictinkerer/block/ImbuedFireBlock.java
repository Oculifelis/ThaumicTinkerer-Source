package com.thaumaturgictinkerer.block;

import com.mojang.serialization.MapCodec;
import com.thaumaturgictinkerer.TTDataMaps;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jspecify.annotations.Nullable;

/**
 * Imbued fire (TT FIRE_IGNIS/AER/AQUA/TERRA/ORDO/PERDITIO). It only burns blocks it can transmute: each block in the
 * {@code thaumaturgictinkerer:fire_transmutation} data map names what every fire turns it into. A fire spreads along its
 * fuel, ageing as it goes; the age-0 fire lit by the item is a source that never burns out on its own.
 */
public class ImbuedFireBlock extends BaseFireBlock {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_15;
    private final String aspect;

    public ImbuedFireBlock(Properties properties, String aspect) {
        super(properties, 1f);
        this.aspect = aspect;
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected MapCodec<? extends BaseFireBlock> codec() {
        return simpleCodec(p -> new ImbuedFireBlock(p, aspect));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    public String aspect() {
        return aspect;
    }

    private @Nullable Block result(BlockState target) {
        Map<String, Block> table = target.typeHolder().getData(TTDataMaps.FIRE_TRANSMUTATION);
        return table == null ? null : table.get(aspect);
    }

    @Override
    protected boolean canBurn(BlockState state) {
        return result(state) != null;
    }

    private boolean nearFuel(LevelReader level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (canBurn(level.getBlockState(pos.relative(d)))) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP) || nearFuel(level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(this)) {
            level.scheduleTick(pos, this, 30 + level.getRandom().nextInt(10));
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // TT imbuedFireSpread: off, the fire stays as it is and changes nothing.
        if (!com.thaumaturgictinkerer.TTConfig.fireSpread()) {
            return;
        }
        // TT checked doFireTick: with fire ticks off the fire neither spreads, changes blocks nor burns out.
        if (!level.canSpreadFireAround(pos)) {
            level.scheduleTick(pos, this, 30 + random.nextInt(10));
            return;
        }
        if (level.isRainingAt(pos)) {
            level.removeBlock(pos, false);
            return;
        }
        int age = state.getValue(AGE);
        boolean fuel = nearFuel(level, pos);
        if (age > 0 && !fuel) {
            level.removeBlock(pos, false);
            return;
        }
        if (fuel && random.nextInt(3) == 0) {
            for (Direction d : Direction.values()) {
                BlockPos at = pos.relative(d);
                Block into = result(level.getBlockState(at));
                if (into != null) {
                    level.setBlockAndUpdate(at, into.defaultBlockState());
                    level.playSound(null, at, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5f, 1.4f);
                }
            }
        }
        level.scheduleTick(pos, this, 30 + random.nextInt(10));
        if (age >= 15) {
            return;
        }
        if (age > 0 && random.nextInt(2) == 0) {
            level.setBlock(pos, state.setValue(AGE, age + 1), 4);
        }
        // Spread into air touching fuel, one step older.
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 2, 1))) {
            if (random.nextInt(4) == 0 && level.getBlockState(at).isAir() && nearFuel(level, at)) {
                level.setBlockAndUpdate(at, defaultBlockState().setValue(AGE, Math.max(1, age + 1)));
            }
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(24) == 0) {
            level.playLocalSound(pos, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.6f, 1.2f + random.nextFloat() * 0.4f, false);
        }
        if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.LARGE_SMOKE, pos.getX() + random.nextDouble(), pos.getY() + 0.8, pos.getZ() + random.nextDouble(), 0, 0, 0);
        }
    }
}
