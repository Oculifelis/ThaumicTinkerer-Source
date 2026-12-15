package com.thaumaturgictinkerer.spell;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellStats;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Telekinesis: dropped items and experience orbs within {@code radius} (plus the spell's radius stat) of the point
 * hit, or {@code reach} blocks along the look when cast on the caster, drift towards the caster.
 */
public final class TelekinesisEffect extends AbstractEffectBehavior {
    public static final MapCodec<TelekinesisEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.doubleRange(0, 32).optionalFieldOf("reach", 6.0).forGetter(e -> e.reach),
            Codec.doubleRange(0, 32).optionalFieldOf("radius", 4.0).forGetter(e -> e.radius),
            Codec.doubleRange(0, 4).optionalFieldOf("pull_speed", 0.35).forGetter(e -> e.pullSpeed)).apply(i, TelekinesisEffect::new));

    private final double reach;
    private final double radius;
    private final double pullSpeed;

    public TelekinesisEffect(double reach, double radius, double pullSpeed) {
        this.reach = reach;
        this.radius = radius;
        this.pullSpeed = pullSpeed;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return TTSpellBehaviors.TELEKINESIS.get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        LivingEntity caster = ctx.caster();
        if (caster == null) {
            return;
        }
        Vec3 at = SpellUtil.point(ctx, target, reach);
        double r = radius + ctx.state().get(SpellStats.RADIUS);
        Vec3 home = caster.position().add(0, 1, 0);
        if (caster.isShiftKeyDown()) {
            var hit = SpellUtil.block(ctx, target, reach);
            if (hit.isEmpty()) return;
            var face = hit.get().getDirection();
            home = hit.get().getLocation().add(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.18));
            if (face == net.minecraft.core.Direction.UP
                    && ctx.level().getBlockState(hit.get().getBlockPos()).getBlock() instanceof net.minecraft.world.level.block.HopperBlock) {
                home = Vec3.atBottomCenterOf(hit.get().getBlockPos().above()).add(0, 0.15, 0);
            }
            at = home;
        }
        for (Entity loose : ctx.level().getEntitiesOfClass(Entity.class, new AABB(at, at).inflate(r),
                e -> e instanceof ItemEntity || e instanceof ExperienceOrb)) {
            Vec3 to = home.subtract(loose.position());
            if (to.lengthSqr() > 0.01) {
                loose.setDeltaMovement(to.normalize().scale(Math.min(pullSpeed, to.length())));
                loose.hurtMarked = true;
            }
        }
    }
}
