package com.thaumaturgictinkerer.spell;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * KAMI Experience Drain: {@code xp} experience points of the casting player become {@code centivis} vis in whichever
 * primal a hotbar wand lacks most. Once per cast, whatever the targets; nothing happens without the experience or a
 * wand with room.
 */
public final class XpDrainEffect extends AbstractEffectBehavior {
    public static final MapCodec<XpDrainEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(1, 10000).optionalFieldOf("xp", 15).forGetter(e -> e.xp),
            Codec.intRange(1, 100000).optionalFieldOf("centivis", 500).forGetter(e -> e.centivis)).apply(i, XpDrainEffect::new));

    private static final List<ResourceKey<IAspect>> PRIMALS =
            List.of(TTAspects.AER, TTAspects.TERRA, TTAspects.IGNIS, TTAspects.AQUA, TTAspects.ORDO, TTAspects.PERDITIO);

    private final int xp;
    private final int centivis;

    public XpDrainEffect(int xp, int centivis) {
        this.xp = xp;
        this.centivis = centivis;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return TTSpellBehaviors.XP_DRAIN.get();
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
        if (spendableXp(player) < xp && !player.hasInfiniteMaterials()) {
            return;
        }
        ItemStack wand = ItemStack.EMPTY;
        ResourceKey<IAspect> lowest = null;
        for (ResourceKey<IAspect> aspect : PRIMALS) {
            ItemStack found = WandVisHelper.findWandInHotbarWithRoom(player, aspect, centivis);
            if (found == null || found.isEmpty()) {
                continue;
            }
            if (lowest == null || WandVisHelper.storedIn(found, aspect) < WandVisHelper.storedIn(wand, lowest)) {
                wand = found;
                lowest = aspect;
            }
        }
        if (lowest == null) {
            return;
        }
        WandVisHelper.setStored(wand, lowest, Math.min(WandVisHelper.storedIn(wand, lowest) + centivis, WandVisHelper.capacityOf(wand)));
        if (!player.hasInfiniteMaterials()) {
            player.giveExperiencePoints(-xp);
        }
        ctx.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.3F, 0.6F);
    }

    private static int spendableXp(Player player) {
        int lvl = player.experienceLevel;
        int atLevel = lvl <= 16 ? lvl * (lvl + 6)
                : lvl <= 31 ? (5 * lvl * lvl - 81 * lvl + 720) / 2
                : (9 * lvl * lvl - 325 * lvl + 4440) / 2;
        return atLevel + Math.round(player.experienceProgress * player.getXpNeededForNextLevel());
    }
}
