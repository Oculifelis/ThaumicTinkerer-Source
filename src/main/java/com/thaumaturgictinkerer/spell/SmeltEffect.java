package com.thaumaturgictinkerer.spell;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Fiery Smelting: the block hit (or looked at within {@code reach}) is smelted where it stands. A result that is a
 * block replaces it; anything else drops. Blocks with contents and unbreakable blocks are left alone.
 */
public final class SmeltEffect extends AbstractEffectBehavior {
    public static final MapCodec<SmeltEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.doubleRange(1, 32).optionalFieldOf("reach", 5.0).forGetter(e -> e.reach),
            SpellUtil.SOUND.optionalFieldOf("sound").forGetter(e -> e.sound)).apply(i, SmeltEffect::new));

    private final double reach;
    private final Optional<Holder<SoundEvent>> sound;

    public SmeltEffect(double reach, Optional<Holder<SoundEvent>> sound) {
        this.reach = reach;
        this.sound = sound;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return TTSpellBehaviors.SMELT.get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        SpellUtil.block(ctx, target, reach).ifPresent(hit -> smelt(ctx, hit.getBlockPos()));
    }

    private void smelt(CastContext ctx, BlockPos pos) {
        ServerLevel level = ctx.level();
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0 || level.getBlockEntity(pos) != null
                || ctx.caster() instanceof Player player && !level.mayInteract(player, pos)) {
            return;
        }
        SingleRecipeInput input = new SingleRecipeInput(new ItemStack(state.getBlock().asItem()));
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level);
        if (recipe.isEmpty()) {
            return;
        }
        ItemStack result = recipe.get().value().assemble(input, level.registryAccess());
        if (result.getCount() == 1 && result.isComponentsPatchEmpty() && result.getItem() instanceof BlockItem block
                && block.getBlock().defaultBlockState().canSurvive(level, pos)) {
            level.setBlockAndUpdate(pos, block.getBlock().defaultBlockState());
        } else {
            level.removeBlock(pos, false);
            Block.popResource(level, pos, result);
        }
        Vec3 centre = Vec3.atCenterOf(pos);
        level.sendParticles(ParticleTypes.FLAME, centre.x, centre.y, centre.z, 12, 0.35, 0.35, 0.35, 0.02);
        SpellUtil.play(ctx, sound, centre, 0.6F, 1.2F);
    }
}
