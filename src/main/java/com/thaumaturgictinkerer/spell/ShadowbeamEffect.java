package com.thaumaturgictinkerer.spell;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * KAMI Shadowbeam: a ray stepped {@code step_length} at a time for up to {@code steps} steps from the target point
 * along the cast direction, rebounding off solid blocks at most {@code max_bounces} times. Every creature it passes
 * through other than the caster takes {@code damage_per_power * power} magic damage, once per beam.
 */
public final class ShadowbeamEffect extends AbstractEffectBehavior {
    public static final MapCodec<ShadowbeamEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(1, 1000).optionalFieldOf("steps", 300).forGetter(e -> e.steps),
            Codec.doubleRange(0.1, 2).optionalFieldOf("step_length", 0.5).forGetter(e -> e.stepLength),
            Codec.intRange(0, 64).optionalFieldOf("max_bounces", 6).forGetter(e -> e.maxBounces),
            Codec.floatRange(0, 100).optionalFieldOf("damage_per_power", 8.0F).forGetter(e -> e.damagePerPower),
            SpellUtil.SOUND.optionalFieldOf("sound").forGetter(e -> e.sound)).apply(i, ShadowbeamEffect::new));

    private final int steps;
    private final double stepLength;
    private final int maxBounces;
    private final float damagePerPower;
    private final Optional<Holder<SoundEvent>> sound;

    public ShadowbeamEffect(int steps, double stepLength, int maxBounces, float damagePerPower, Optional<Holder<SoundEvent>> sound) {
        this.steps = steps;
        this.stepLength = stepLength;
        this.maxBounces = maxBounces;
        this.damagePerPower = damagePerPower;
        this.sound = sound;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return TTSpellBehaviors.SHADOWBEAM.get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        ServerLevel level = ctx.level();
        LivingEntity caster = ctx.caster();
        Vec3 pos = target.position();
        Vec3 dir = target.direction().normalize().scale(stepLength);
        Set<Entity> hit = new HashSet<>();
        int bounces = 0;
        for (int step = 0; step < steps && bounces <= maxBounces; step++) {
            Vec3 next = pos.add(dir);
            BlockPos from = BlockPos.containing(pos);
            BlockPos to = BlockPos.containing(next);
            if (!level.getBlockState(to).getCollisionShape(level, to).isEmpty()) {
                dir = new Vec3(from.getX() != to.getX() ? -dir.x : dir.x, from.getY() != to.getY() ? -dir.y : dir.y,
                        from.getZ() != to.getZ() ? -dir.z : dir.z);
                bounces++;
                continue;
            }
            pos = next;
            if (step % 2 == 0) {
                level.sendParticles(ParticleTypes.WITCH, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
            }
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(0.4),
                    e -> e != caster && e.isAlive() && !ctx.isAlly(e))) {
                if (hit.add(victim)) {
                    victim.hurtServer(level, level.damageSources().indirectMagic(caster, caster), damagePerPower * power);
                }
            }
        }
        SpellUtil.play(ctx, sound, target.position(), 0.3F, 1.6F);
    }
}
