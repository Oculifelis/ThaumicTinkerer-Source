package com.thaumaturgictinkerer.spell;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thaumaturgictinkerer.device.BlockMover;
import com.thaumaturgictinkerer.transvector.DislocatorBlockEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Dislocation: with nothing carried, the block hit is lifted out of the world, contents and all, and carried by the
 * caster (the {@code thaumaturgictinkerer:dislocated} attachment). Cast again to set it down on the face hit. TC4 charged
 * five times as much for a block with contents and twenty for a spawner; the spell's own vis pays the plain price
 * and {@code extra_cost} (centivis) is drawn from a hotbar wand once for every step above it.
 */
public final class DislocateEffect extends AbstractEffectBehavior {
    public static final MapCodec<DislocateEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.doubleRange(1, 32).optionalFieldOf("reach", 5.0).forGetter(e -> e.reach),
            Codec.intRange(1, 100).optionalFieldOf("contents_multiplier", 5).forGetter(e -> e.contentsMultiplier),
            Codec.intRange(1, 100).optionalFieldOf("spawner_multiplier", 20).forGetter(e -> e.spawnerMultiplier),
            SpellUtil.CENTIVIS.optionalFieldOf("extra_cost", Map.of()).forGetter(e -> e.extraCost),
            SpellUtil.SOUND.optionalFieldOf("sound").forGetter(e -> e.sound)).apply(i, DislocateEffect::new));

    private final double reach;
    private final int contentsMultiplier;
    private final int spawnerMultiplier;
    private final Map<ResourceKey<IAspect>, Integer> extraCost;
    private final Optional<Holder<SoundEvent>> sound;

    public DislocateEffect(double reach, int contentsMultiplier, int spawnerMultiplier, Map<ResourceKey<IAspect>, Integer> extraCost,
                           Optional<Holder<SoundEvent>> sound) {
        this.reach = reach;
        this.contentsMultiplier = contentsMultiplier;
        this.spawnerMultiplier = spawnerMultiplier;
        this.extraCost = extraCost;
        this.sound = sound;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return TTSpellBehaviors.DISLOCATE.get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        LivingEntity caster = ctx.caster();
        if (caster == null || index > 0) {
            return;
        }
        Optional<BlockHitResult> hit = SpellUtil.block(ctx, target, reach);
        if (hit.isEmpty()) {
            return;
        }
        if (caster.getData(TTSpellBehaviors.DISLOCATED).isEmpty()) {
            lift(ctx, caster, hit.get().getBlockPos());
        } else {
            BlockPos placed = placeCarried(ctx.level(), caster, hit.get());
            if (placed != null) {
                effects(ctx, placed, 0.8F);
            }
        }
    }

    private void lift(CastContext ctx, LivingEntity caster, BlockPos pos) {
        ServerLevel level = ctx.level();
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || DislocatorBlockEntity.isImmovable(level, pos, state)
                || caster instanceof Player player && !level.mayInteract(player, pos)) {
            return;
        }
        int scale = level.getBlockEntity(pos) == null ? 1 : state.is(Blocks.SPAWNER) ? spawnerMultiplier : contentsMultiplier;
        if (scale > 1) {
            Map<ResourceKey<IAspect>, Integer> cost = new HashMap<>();
            extraCost.forEach((aspect, amount) -> cost.put(aspect, amount * (scale - 1)));
            if (!SpellUtil.payExtra(caster, cost)) {
                return;
            }
        }
        BlockMover lifted = BlockMover.take(level, pos);
        if (!BlockMover.clear(level, pos)) {
            return;
        }
        caster.setData(TTSpellBehaviors.DISLOCATED, List.of(lifted));
        effects(ctx, pos, 1.4F);
    }

    /** Sets down the carried block, returning the position only after the write succeeds. */
    public static @Nullable BlockPos placeCarried(ServerLevel level, LivingEntity caster, BlockHitResult hit) {
        List<BlockMover> carrying = caster.getData(TTSpellBehaviors.DISLOCATED);
        if (carrying.isEmpty()) {
            return null;
        }
        BlockMover held = carrying.getFirst();
        BlockPos pos = hit.getBlockPos();
        BlockPos at = level.getBlockState(pos).canBeReplaced() ? pos : pos.relative(hit.getDirection());
        if (!level.getBlockState(at).canBeReplaced() || !held.state().canSurvive(level, at)
                || caster instanceof Player player && !level.mayInteract(player, at) || !held.placeAt(level, at)) {
            return null;
        }
        caster.setData(TTSpellBehaviors.DISLOCATED, List.of());
        return at;
    }

    private void effects(CastContext ctx, BlockPos pos, float pitch) {
        Vec3 centre = Vec3.atCenterOf(pos);
        ctx.level().sendParticles(ParticleTypes.PORTAL, centre.x, centre.y, centre.z, 20, 0.4, 0.4, 0.4, 0.2);
        SpellUtil.play(ctx, sound, centre, 0.8F, pitch);
    }
}
