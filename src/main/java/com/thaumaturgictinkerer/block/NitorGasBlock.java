package com.thaumaturgictinkerer.block;

import com.thaumaturgictinkerer.TTKRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The invisible light a Bright Nitor leaves at its carrier's head (TT BlockNitorGas). Every second it checks for a
 * player carrying a Bright Nitor right next to it and vanishes once there is none.
 */
public class NitorGasBlock extends AirBlock {
    public NitorGasBlock(Properties properties) {
        super(properties);
    }

    public static void place(Level level, BlockPos pos) {
        BlockState there = level.getBlockState(pos);
        if (there.isAir() && !there.is(TTKRegistry.NITOR_GAS.get())) {
            level.setBlock(pos, TTKRegistry.NITOR_GAS.get().defaultBlockState(), 2);
            level.scheduleTick(pos, TTKRegistry.NITOR_GAS.get(), 20);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean carried = !level.getEntitiesOfClass(Player.class, new AABB(pos).inflate(1),
                p -> p.getInventory().contains(s -> s.is(TTKRegistry.BRIGHT_NITOR.get()))).isEmpty();
        if (carried) {
            level.scheduleTick(pos, this, level.dimensionType().hasCeiling() ? 60 : 20);
        } else {
            level.removeBlock(pos, false);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < 0.03f) {
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 0, 0.01, 0);
        }
    }
}
