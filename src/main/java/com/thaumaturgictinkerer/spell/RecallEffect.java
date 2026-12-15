package com.thaumaturgictinkerer.spell;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;

/** Recall offers carried gate links or starts a timed expedition when the caster sneaks. */
public final class RecallEffect extends AbstractEffectBehavior {
    public static final MapCodec<RecallEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            SpellUtil.SOUND.optionalFieldOf("sound").forGetter(e -> e.sound)).apply(i, RecallEffect::new));

    private final Optional<Holder<SoundEvent>> sound;

    public RecallEffect(Optional<Holder<SoundEvent>> sound) {
        this.sound = sound;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return TTSpellBehaviors.RECALL.get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        if (index > 0 || !(ctx.caster() instanceof Player player)) {
            return;
        }
        if (player.isShiftKeyDown()) {
            Expedition.start(player, ctx.level());
        } else {
            RecallMenu.cast(player, ctx.level(), sound);
        }
    }
}
