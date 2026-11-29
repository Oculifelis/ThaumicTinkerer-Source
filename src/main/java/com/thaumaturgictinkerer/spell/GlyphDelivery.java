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
 * Glyph: a rune drawn on the floor where the spell lands (or where the caster looks). The rest of the spell fires at
 * each creature that steps on it, the caster excepted, until it has fired {@code triggers} times or {@code duration}
 * ticks pass. A creature it has hit is safe for {@code rearm} ticks. Radius and Duration modifiers scale it.
 */
public final class GlyphDelivery implements SpellBehavior {
    public static final MapCodec<GlyphDelivery> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(1, 72000).optionalFieldOf("duration", 600).forGetter(e -> e.duration),
            Codec.floatRange(0.25F, 8).optionalFieldOf("radius", 1.0F).forGetter(e -> e.radius),
            Codec.intRange(1, 1200).optionalFieldOf("rearm", 40).forGetter(e -> e.rearm),
            Codec.intRange(1, 1000).optionalFieldOf("triggers", 8).forGetter(e -> e.triggers),
            Codec.floatRange(1, 64).optionalFieldOf("reach", 12.0F).forGetter(e -> e.reach),
            SpellUtil.SOUND.optionalFieldOf("sound").forGetter(e -> e.sound)).apply(i, GlyphDelivery::new));

    private final int duration;
    private final float radius;
    private final int rearm;
    private final int triggers;
    private final float reach;
    private final Optional<Holder<SoundEvent>> sound;

    public GlyphDelivery(int duration, float radius, int rearm, int triggers, float reach, Optional<Holder<SoundEvent>> sound) {
        this.duration = duration;
        this.radius = radius;
        this.rearm = rearm;
        this.triggers = triggers;
        this.reach = reach;
        this.sound = sound;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return TTSpellBehaviors.GLYPH.get();
    }

    @Override
    public void execute(CastContext ctx, List<SpellTarget> targets) {
        if (!ctx.hasNext() || targets.isEmpty()) {
            return;
        }
        Vec3 at = SpellUtil.ground(ctx, targets.getFirst(), reach);
        float r = radius * Math.max(0.25F, ctx.state().get(SpellStats.RADIUS));
        int time = Math.round(duration * Math.max(0.1F, ctx.state().get(SpellStats.DURATION)));
        LingeringSpells.add(ctx.level(), at, r, 1.5, ctx.continuation(), ctx.casterId(), time, 0, rearm, triggers, 16,
                ParticleTypes.ENCHANT);
        ctx.level().sendParticles(ParticleTypes.ENCHANT, at.x, at.y + 0.1, at.z, 30, r * 0.5, 0.05, r * 0.5, 0.5);
        SpellUtil.play(ctx, sound, at, 0.8F, 1.0F);
    }
}
