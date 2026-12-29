package com.thaumaturgictinkerer.spell;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Updraft: the target creature (the caster, when cast on itself) is flung along the cast direction at
 * {@code speed * power} blocks a tick, capped at {@code max_speed}, and its fall so far is forgiven.
 */
public final class FlingEffect extends AbstractEffectBehavior {
    public static final MapCodec<FlingEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.floatRange(0, 10).optionalFieldOf("speed", 1.6F).forGetter(e -> e.speed),
            Codec.floatRange(0, 10).optionalFieldOf("max_speed", 3.0F).forGetter(e -> e.maxSpeed),
            SpellUtil.SOUND.optionalFieldOf("sound").forGetter(e -> e.sound)).apply(i, FlingEffect::new));

    private final float speed;
    private final float maxSpeed;
    private final Optional<Holder<SoundEvent>> sound;

    public FlingEffect(float speed, float maxSpeed, Optional<Holder<SoundEvent>> sound) {
        this.speed = speed;
        this.maxSpeed = maxSpeed;
        this.sound = sound;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return TTSpellBehaviors.FLING.get();
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        // The flight switch (TT modFlight): off, the Updraft does nothing.
        if (!com.thaumaturgictinkerer.TTConfig.flight() || !(target.entity().orElse(null) instanceof LivingEntity living)) {
            return;
        }
        Vec3 dir = SpellUtil.onCaster(ctx, target) ? living.getLookAngle() : target.direction().normalize();
        living.setDeltaMovement(dir.scale(Math.min(maxSpeed, speed * power)));
        living.hurtMarked = true;
        living.resetFallDistance();
        ctx.level().sendParticles(ParticleTypes.CLOUD, living.getX(), living.getY(), living.getZ(), 12, 0.3, 0.1, 0.3, 0.05);
        SpellUtil.play(ctx, sound, living.position(), 0.8F, 1.2F);
    }
}
