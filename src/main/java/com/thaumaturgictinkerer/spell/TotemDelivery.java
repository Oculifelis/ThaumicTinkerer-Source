package com.thaumaturgictinkerer.spell;

import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellStats;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;

/**
 * Totem: a standing point of magic where the spell lands (or where the caster looks). Every {@code pulse} ticks for
 * {@code duration} ticks it fires the rest of the spell at up to {@code max_targets} creatures within {@code radius},
 * the caster included, so it serves healing as well as harm. Radius and Duration modifiers scale it.
 */
public final class TotemDelivery implements SpellBehavior {
    public static final MapCodec<TotemDelivery> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(1, 72000).optionalFieldOf("duration", 300).forGetter(e -> e.duration),
            Codec.intRange(5, 1200).optionalFieldOf("pulse", 40).forGetter(e -> e.pulse),
            Codec.floatRange(0.5F, 16).optionalFieldOf("radius", 4.0F).forGetter(e -> e.radius),
            Codec.intRange(1, 64).optionalFieldOf("max_targets", 6).forGetter(e -> e.maxTargets),
            Codec.floatRange(1, 64).optionalFieldOf("reach", 12.0F).forGetter(e -> e.reach),
            SpellUtil.SOUND.optionalFieldOf("sound").forGetter(e -> e.sound)).apply(i, TotemDelivery::new));

    private final int duration;
    private final int pulse;
    private final float radius;
    private final int maxTargets;
    private final float reach;
    private final Optional<Holder<SoundEvent>> sound;

    public TotemDelivery(int duration, int pulse, float radius, int maxTargets, float reach, Optional<Holder<SoundEvent>> sound) {
        this.duration = duration;
        this.pulse = pulse;
        this.radius = radius;
        this.maxTargets = maxTargets;
        this.reach = reach;
        this.sound = sound;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return TTSpellBehaviors.TOTEM.get();
    }

    @Override
    public void execute(CastContext ctx, List<SpellTarget> targets) {
        if (!ctx.hasNext() || targets.isEmpty()) {
            return;
        }
        Vec3 at = SpellUtil.ground(ctx, targets.getFirst(), reach);
        float r = radius * Math.max(0.25F, ctx.state().get(SpellStats.RADIUS));
        int time = Math.round(duration * Math.max(0.1F, ctx.state().get(SpellStats.DURATION)));
        LingeringSpells.add(ctx.level(), at, r, r, ctx.continuation(), ctx.casterId(), time, pulse, 0,
                Integer.MAX_VALUE, maxTargets, ParticleTypes.WITCH);
        ctx.level().sendParticles(ParticleTypes.WITCH, at.x, at.y + 0.5, at.z, 20, 0.3, 0.6, 0.3, 0.02);
        SpellUtil.play(ctx, sound, at, 0.8F, 0.8F);
    }
}
