package com.thaumaturgictinkerer.spell;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/**
 * Dispel: strips effects from the creature reached. Cast on the caster or an ally it lifts harmful effects; on anyone
 * else it strips their beneficial ones. It removes {@code count + count_per_power * power} effects, longest first.
 * Effects in the {@code keep} tag are never touched.
 */
public final class DispelEffect extends AbstractEffectBehavior {
    public static final MapCodec<DispelEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(0, 64).optionalFieldOf("count", 1).forGetter(e -> e.count),
            Codec.floatRange(0, 64).optionalFieldOf("count_per_power", 1.0F).forGetter(e -> e.perPower),
            TagKey.codec(Registries.MOB_EFFECT).optionalFieldOf("keep").forGetter(e -> e.keep),
            Codec.floatRange(1, 64).optionalFieldOf("reach", 16.0F).forGetter(e -> e.reach),
            SpellUtil.SOUND.optionalFieldOf("sound").forGetter(e -> e.sound)).apply(i, DispelEffect::new));

    private final int count;
    private final float perPower;
    private final Optional<TagKey<MobEffect>> keep;
    private final float reach;
    private final Optional<Holder<SoundEvent>> sound;

    public DispelEffect(int count, float perPower, Optional<TagKey<MobEffect>> keep, float reach, Optional<Holder<SoundEvent>> sound) {
        this.count = count;
        this.perPower = perPower;
        this.keep = keep;
        this.reach = reach;
        this.sound = sound;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return TTSpellBehaviors.DISPEL.get();
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        LivingEntity living = target.entity().orElse(null) instanceof LivingEntity l ? l : null;
        if (living == ctx.caster()) {
            // Straight under the origin: the creature looked at, else the caster.
            living = SpellUtil.lookedAt(ctx, target, reach).orElse(living);
        }
        if (living == null || !ctx.budget().claim(living)) {
            return;
        }
        MobEffectCategory strip = living == ctx.caster() || ctx.isAlly(living) ? MobEffectCategory.HARMFUL : MobEffectCategory.BENEFICIAL;
        List<MobEffectInstance> found = new ArrayList<>();
        for (MobEffectInstance e : living.getActiveEffects()) {
            if (e.getEffect().value().getCategory() == strip && keep.map(t -> !e.getEffect().is(t)).orElse(true)) {
                found.add(e);
            }
        }
        found.sort((a, b) -> Integer.compare(b.getDuration(), a.getDuration()));
        int n = Math.min(found.size(), Math.round(count + perPower * power));
        for (int k = 0; k < n; k++) {
            living.removeEffect(found.get(k).getEffect());
        }
        if (n > 0) {
            ctx.level().sendParticles(ParticleTypes.END_ROD, living.getX(), living.getY(1.0), living.getZ(), 10 + 4 * n, 0.3, 0.4, 0.3, 0.04);
            SpellUtil.play(ctx, sound, living.position(), 0.8F, 1.4F);
        }
    }
}
