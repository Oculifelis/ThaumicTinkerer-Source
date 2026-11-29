package com.thaumaturgictinkerer.spell;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;

/**
 * Healing: the creature hit is healed {@code heal_per_power * power}. Cast on the caster, it heals the creature the
 * caster looks at within {@code reach}, or the caster when there is none, as the TC4 focus did.
 */
public final class MendEffect extends AbstractEffectBehavior {
    public static final MapCodec<MendEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.doubleRange(0, 32).optionalFieldOf("reach", 6.0).forGetter(e -> e.reach),
            Codec.floatRange(0, 100).optionalFieldOf("heal_per_power", 2.0F).forGetter(e -> e.healPerPower)).apply(i, MendEffect::new));

    private final double reach;
    private final float healPerPower;

    public MendEffect(double reach, float healPerPower) {
        this.reach = reach;
        this.healPerPower = healPerPower;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return TTSpellBehaviors.MEND.get();
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        LivingEntity living;
        if (SpellUtil.onCaster(ctx, target)) {
            living = SpellUtil.lookedAt(ctx, target, reach).orElse(ctx.caster());
        } else if (target.entity().orElse(null) instanceof LivingEntity hit) {
            living = hit;
        } else {
            return;
        }
        if (!living.isAlive() || living.getHealth() >= living.getMaxHealth()) {
            return;
        }
        living.heal(healPerPower * power);
        ctx.level().sendParticles(ParticleTypes.HEART, living.getX(), living.getY(1), living.getZ(), 2, 0.3, 0.2, 0.3, 0);
    }
}
