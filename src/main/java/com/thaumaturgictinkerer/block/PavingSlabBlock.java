package com.thaumaturgictinkerer.block;

import com.leclowndu93150.thaumaturge.content.particle.BlockRunesParticleOptions;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thaumaturgictinkerer.TTKRegistry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Paving Slab of Travel and Paving Slab of Warding (TT BlockTravelSlab, BlockWardSlab): slabs of Thaumaturge's paving
 * stones. Both give Speed II and Jump Boost to creatures walking on them, as in TT. The warding slab also keeps
 * creatures other than players from crossing it, like a Paving Stone of Warding, unless it has a redstone signal.
 */
public class PavingSlabBlock extends SlabBlock implements EntityBlock {
    public static final MapCodec<PavingSlabBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.BOOL.fieldOf("warding").forGetter(b -> b.warding), propertiesCodec()).apply(i, PavingSlabBlock::new));
    private final boolean warding;

    public PavingSlabBlock(boolean warding, Properties properties) {
        super(properties);
        this.warding = warding;
    }

    @Override
    public MapCodec<? extends SlabBlock> codec() {
        return CODEC;
    }

    public boolean warding() {
        return warding;
    }

    /** TT's paving step: Speed II and Jump Boost for two seconds. */
    public static void travel(Level level, Entity entity) {
        if (!level.isClientSide() && entity instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 1, false, false));
            living.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 40, 0, false, false));
        }
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        super.stepOn(level, pos, state, entity);
        travel(level, entity);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return warding ? new WardSlabBlockEntity(pos, state) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !warding || level.isClientSide() || type != TTKRegistry.WARD_SLAB_BE.get() ? null
                : (BlockEntityTicker<T>) (BlockEntityTicker<WardSlabBlockEntity>) WardSlabBlockEntity::serverTick;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        if (warding) WardSlabBlockEntity.lower(level, pos);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!warding) return;
        if (level.hasNeighborSignal(pos)) {
            for (int i = 0; i < 2; i++) runes(level, pos, 0.7, 0.2f + random.nextFloat() * 0.4f, random.nextFloat() * 0.3f, 0.8f + random.nextFloat() * 0.2f, 20, -0.02f);
            return;
        }
        if (level.getBlockState(pos.above()).is(TTBlocks.BARRIER.get())) {
            for (int i = 0; i < 3; i++) runes(level, pos, 0.7, 0.9f + random.nextFloat() * 0.1f, random.nextFloat() * 0.3f, random.nextFloat() * 0.3f, 24, -0.02f);
            return;
        }
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(1), e -> !(e instanceof Player));
        if (!near.isEmpty()) {
            runes(level, pos, 0.6 + random.nextFloat() * Math.max(0.8f, near.getFirst().getEyeHeight()),
                    0.6f + random.nextFloat() * 0.4f, 0f, 0.3f + random.nextFloat() * 0.7f, 20, 0f);
        }
    }

    private static void runes(Level level, BlockPos pos, double y, float r, float g, float b, int duration, float gravity) {
        level.addParticle(new BlockRunesParticleOptions(r, g, b, duration, gravity, false), pos.getX() + 0.5, pos.getY() + y, pos.getZ() + 0.5, 0, 0, 0);
    }
}
