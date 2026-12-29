package com.thaumaturgictinkerer.spell;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;

/**
 * Ender Chest: the casting player's ender chest opens, wherever they are. Once per cast, whatever the targets. With
 * EnderStorage installed it can be tied to an EnderStorage chest instead ({@code EnderStorageHook}).
 */
public final class EnderChestEffect extends AbstractEffectBehavior {
    public static final MapCodec<EnderChestEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            SpellUtil.SOUND.optionalFieldOf("sound").forGetter(e -> e.sound)).apply(i, EnderChestEffect::new));

    private final Optional<Holder<SoundEvent>> sound;

    public EnderChestEffect(Optional<Holder<SoundEvent>> sound) {
        this.sound = sound;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return TTSpellBehaviors.ENDER_CHEST.get();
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
        if (com.thaumaturgictinkerer.TTConfig.enderStorage() && player instanceof net.minecraft.server.level.ServerPlayer sp
                && com.thaumaturgictinkerer.compat.enderstorage.EnderStorageHook.cast(sp, target)) {
            SpellUtil.play(ctx, sound, player.position(), 0.6F, 1.0F);
            return;
        }
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> ChestMenu.threeRows(id, inv, p.getEnderChestInventory()),
                Component.translatable("container.enderchest")));
        SpellUtil.play(ctx, sound, player.position(), 0.6F, 1.0F);
    }
}
