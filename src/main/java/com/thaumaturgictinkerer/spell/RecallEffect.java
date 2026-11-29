package com.thaumaturgictinkerer.spell;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.kami.KamiGear;
import com.thaumaturgictinkerer.kami.WarpGateBlockEntity;
import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * KAMI Recall: the casting player returns to the warp gate the first bound Sky Pearl in their hotbar points at, in the
 * same world. Once per cast, whatever the targets. The vis is the spell's (the part's {@code vis} field).
 */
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
        ServerLevel level = ctx.level();
        for (int i = 0; i < 9; i++) {
            ItemStack pearl = player.getInventory().getItem(i);
            GlobalPos link = pearl.is(TTKRegistry.SKY_PEARL.get()) ? pearl.get(KamiGear.GATE_LINK.get()) : null;
            if (link == null) {
                continue;
            }
            if (!link.dimension().equals(level.dimension()) || !(level.getBlockEntity(link.pos()) instanceof WarpGateBlockEntity)) {
                player.displayClientMessage(Component.translatable("message.thaumaturgictinkerer.warp_gate.other_world"), true);
                return;
            }
            Vec3 arrive = Vec3.atBottomCenterOf(link.pos().above());
            SpellUtil.play(ctx, sound, player.position(), 1.0F, 1.0F);
            player.teleportTo(arrive.x, arrive.y, arrive.z);
            SpellUtil.play(ctx, sound, arrive, 1.0F, 1.0F);
            return;
        }
        player.displayClientMessage(Component.translatable("message.thaumaturgictinkerer.focus_recall.no_pearl"), true);
    }
}
