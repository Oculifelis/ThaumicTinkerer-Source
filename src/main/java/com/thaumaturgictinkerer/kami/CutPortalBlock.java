package com.thaumaturgictinkerer.kami;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A piece of portal set into warded glass: a one-block Nether or End portal that needs no frame. Walking into it takes
 * you there with {@link DimensionHop}. Like a real Nether portal, the Nether piece now and then lets a zombified
 * piglin through in the overworld.
 */
public class CutPortalBlock extends Block {
    private final DimensionHop.Kind kind;

    public CutPortalBlock(Properties properties, DimensionHop.Kind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        if (!level.isClientSide() && entity.canUsePortal(false)) {
            DimensionHop.travel(entity, kind);
        }
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (kind == DimensionHop.Kind.NETHER && level.dimension().equals(Level.OVERWORLD) && level.isSpawningMonsters()
                && random.nextInt(2000) < level.getDifficulty().getId()) {
            BlockPos floor = pos;
            while (floor.getY() > level.getMinY() && !level.getBlockState(floor.below()).isFaceSturdy(level, floor.below(), net.minecraft.core.Direction.UP)) {
                floor = floor.below();
            }
            Entity piglin = EntityType.ZOMBIFIED_PIGLIN.spawn(level, floor, EntitySpawnReason.STRUCTURE);
            if (piglin != null) {
                piglin.setPortalCooldown();
            }
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(100) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS,
                    0.5f, random.nextFloat() * 0.4f + 0.8f, false);
        }
        for (int i = 0; i < 4; i++) {
            level.addParticle(kind == DimensionHop.Kind.NETHER ? ParticleTypes.PORTAL : ParticleTypes.REVERSE_PORTAL,
                    pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(),
                    (random.nextDouble() - 0.5) * 0.5, (random.nextDouble() - 0.5) * 0.5, (random.nextDouble() - 0.5) * 0.5);
        }
    }
}
