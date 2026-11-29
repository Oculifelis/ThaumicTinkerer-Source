package com.thaumaturgictinkerer.spell;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellStats;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Deflection: projectiles within {@code radius} (plus the spell's radius stat) of the target that the caster did not
 * fire are turned straight away from it, at least {@code min_speed} fast.
 */
public final class DeflectEffect extends AbstractEffectBehavior {
    public static final MapCodec<DeflectEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.doubleRange(0, 32).optionalFieldOf("radius", 4.0).forGetter(e -> e.radius),
            Codec.doubleRange(0, 8).optionalFieldOf("min_speed", 0.5).forGetter(e -> e.minSpeed)).apply(i, DeflectEffect::new));

    private final double radius;
    private final double minSpeed;

    public DeflectEffect(double radius, double minSpeed) {
        this.radius = radius;
        this.minSpeed = minSpeed;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return TTSpellBehaviors.DEFLECT.get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        Vec3 centre = target.entity().map(e -> e.getBoundingBox().getCenter()).orElse(target.position());
        double r = radius + ctx.state().get(SpellStats.RADIUS);
        for (Projectile p : ctx.level().getEntitiesOfClass(Projectile.class, new AABB(centre, centre).inflate(r),
                p -> p.getOwner() != ctx.caster())) {
            Vec3 away = p.position().subtract(centre).normalize();
            double speed = Math.max(minSpeed, p.getDeltaMovement().length());
            p.setDeltaMovement(away.scale(speed));
            p.hurtMarked = true;
            ctx.level().sendParticles(ParticleTypes.ENCHANTED_HIT, p.getX(), p.getY(), p.getZ(), 3, 0.1, 0.1, 0.1, 0);
        }
    }
}
