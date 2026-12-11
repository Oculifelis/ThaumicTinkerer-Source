package com.thaumaturgictinkerer.spell;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Vein: breaks the block reached and every touching block of the same kind, up to {@code blocks + blocks_per_power *
 * power} (never above {@code max_blocks}). Only blocks in the {@code mineable} tag start a vein, so it follows ores and
 * logs, not a stone wall. A player caster breaks each block as if by hand, so claims and drops work as usual.
 */
public final class VeinEffect extends AbstractEffectBehavior {
    public static final MapCodec<VeinEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(1, 512).optionalFieldOf("blocks", 6).forGetter(e -> e.blocks),
            Codec.floatRange(0, 256).optionalFieldOf("blocks_per_power", 6.0F).forGetter(e -> e.perPower),
            Codec.intRange(1, 512).optionalFieldOf("max_blocks", 64).forGetter(e -> e.maxBlocks),
            TagKey.codec(Registries.BLOCK).fieldOf("mineable").forGetter(e -> e.mineable),
            Codec.floatRange(1, 64).optionalFieldOf("reach", 8.0F).forGetter(e -> e.reach),
            SpellUtil.SOUND.optionalFieldOf("sound").forGetter(e -> e.sound)).apply(i, VeinEffect::new));

    private final int blocks;
    private final float perPower;
    private final int maxBlocks;
    private final TagKey<Block> mineable;
    private final float reach;
    private final Optional<Holder<SoundEvent>> sound;

    public VeinEffect(int blocks, float perPower, int maxBlocks, TagKey<Block> mineable, float reach, Optional<Holder<SoundEvent>> sound) {
        this.blocks = blocks;
        this.perPower = perPower;
        this.maxBlocks = maxBlocks;
        this.mineable = mineable;
        this.reach = reach;
        this.sound = sound;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return TTSpellBehaviors.VEIN.get();
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        BlockPos start = SpellUtil.block(ctx, target, reach).map(h -> h.getBlockPos()).orElse(null);
        if (start == null) {
            return;
        }
        ServerLevel level = ctx.level();
        BlockState kind = level.getBlockState(start);
        if (!kind.is(mineable) || kind.getDestroySpeed(level, start) < 0) {
            return;
        }
        int limit = Math.min(maxBlocks, Math.round(blocks + perPower * power));
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start);
        int broken = 0;
        while (!queue.isEmpty() && broken < limit) {
            BlockPos pos = queue.poll();
            if (!level.getBlockState(pos).is(kind.getBlock()) || !ctx.budget().claim(pos)) {
                continue;
            }
            boolean done = ctx.caster() instanceof ServerPlayer player ? breakVeinBlock(level, pos, player) : level.destroyBlock(pos, true, ctx.caster());
            if (!done) {
                continue;
            }
            broken++;
            for (BlockPos next : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                BlockPos n = next.immutable();
                if (seen.add(n) && level.getBlockState(n).is(kind.getBlock())) {
                    queue.add(n);
                }
            }
        }
        if (broken > 0) {
            SpellUtil.play(ctx, sound, start.getCenter(), 0.8F, 1.0F);
        }
    }

    /** Preserves player claim/event checks while ensuring pickaxe-gated ores drop survival loot when cast with a wand. */
    public static boolean breakVeinBlock(ServerLevel level, BlockPos pos, ServerPlayer player) {
        BlockState state = level.getBlockState(pos);
        boolean needsFallbackDrops = !player.isCreative() && state.requiresCorrectToolForDrops() && !player.hasCorrectToolForDrops(state);
        BlockEntity be = needsFallbackDrops ? level.getBlockEntity(pos) : null;
        if (!player.gameMode.destroyBlock(pos)) {
            return false;
        }
        if (needsFallbackDrops) {
            Block.dropResources(state, level, pos, be, player, new ItemStack(Items.NETHERITE_PICKAXE));
        }
        return true;
    }
}
