package com.thaumaturgictinkerer.block;

import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.thaumaturgictinkerer.TTKRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * TT TileWardedSlab: every quarter second, creatures other than players that are off the ground above the slab are
 * pushed back; every five seconds the two blocks above fill with Thaumaturge's warding barrier, which only stops
 * creatures. A redstone signal turns the ward off and clears the barrier.
 */
public class WardSlabBlockEntity extends BlockEntity {
    private static final int HEIGHT = 2;

    public WardSlabBlockEntity(BlockPos pos, BlockState state) {
        super(TTKRegistry.WARD_SLAB_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WardSlabBlockEntity be) {
        long clock = level.getGameTime() + Math.floorMod(pos.asLong(), 100L);
        boolean powered = level.hasNeighborSignal(pos);
        if (clock % 5 == 0 && !powered) {
            AABB region = new AABB(pos).expandTowards(0, HEIGHT + 1, 0).inflate(0.1);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, region, c -> !(c instanceof Player) && !c.onGround())) {
                float yaw = (e.getYRot() + 180f) * (float) Math.PI / 180f;
                e.push(-Math.sin(yaw) * 0.2, -0.1, Math.cos(yaw) * 0.2);
            }
        }
        if (clock % 20 == 0 && powered) {
            lower(level, pos);
        } else if (clock % 100 == 0 && !powered) {
            for (int h = 1; h <= HEIGHT; h++) {
                BlockPos at = pos.above(h);
                if (level.getBlockState(at).isAir()) {
                    level.setBlock(at, TTBlocks.BARRIER.get().defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
    }

    /** Clears this slab's barrier column. */
    public static void lower(Level level, BlockPos pos) {
        for (int h = 1; h <= HEIGHT; h++) {
            BlockPos at = pos.above(h);
            if (level.getBlockState(at).is(TTBlocks.BARRIER.get())) {
                level.removeBlock(at, false);
            }
        }
    }
}
