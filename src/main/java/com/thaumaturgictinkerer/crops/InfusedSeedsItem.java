package com.thaumaturgictinkerer.crops;

import com.thaumaturgictinkerer.TTComponents;
import com.thaumaturgictinkerer.TTKRegistry;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Infused Seeds (TT INFUSED_SEEDS): an aspect and its primal tendencies. Planted on farmland they turn it into
 * Infused Farmland and grow an Infused Grain crop of that aspect.
 */
public class InfusedSeedsItem extends Item {
    public InfusedSeedsItem(Properties properties) {
        super(properties);
    }

    public static Identifier aspect(ItemStack stack) {
        return stack.getOrDefault(TTComponents.CROP_ASPECT.get(), InfusedGrainBlockEntity.DEFAULT);
    }

    public static Map<String, Integer> tendencies(ItemStack stack) {
        return stack.getOrDefault(TTComponents.TENDENCIES.get(), Map.of());
    }

    public static ItemStack write(ItemStack stack, Identifier aspect, Map<String, Integer> tendencies) {
        stack.set(TTComponents.CROP_ASPECT.get(), aspect);
        Map<String, Integer> normalized = CropGenes.normalizeGenes(tendencies);
        if (normalized.isEmpty()) {
            stack.remove(TTComponents.TENDENCIES.get());
        } else {
            stack.set(TTComponents.TENDENCIES.get(), Map.copyOf(normalized));
        }
        return stack;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos soil = context.getClickedPos();
        BlockState below = level.getBlockState(soil);
        boolean farmland = below.is(Blocks.FARMLAND) || below.is(TTKRegistry.INFUSED_FARMLAND.get());
        if (context.getClickedFace() != Direction.UP || !farmland || !level.getBlockState(soil.above()).isAir()
                || context.getPlayer() != null && !context.getPlayer().mayUseItemAt(soil.above(), Direction.UP, context.getItemInHand())) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack stack = context.getItemInHand();
            if (!below.is(TTKRegistry.INFUSED_FARMLAND.get())) {
                level.setBlock(soil, TTKRegistry.INFUSED_FARMLAND.get().defaultBlockState(), Block.UPDATE_ALL);
            }
            Identifier aspect = aspect(stack);
            level.setBlock(soil.above(), TTKRegistry.INFUSED_GRAIN.get().defaultBlockState()
                    .setValue(InfusedGrainBlock.LOOK, CropGenes.Look.of(aspect)), Block.UPDATE_ALL);
            if (level.getBlockEntity(soil.above()) instanceof InfusedGrainBlockEntity grain) {
                grain.set(aspect, tendencies(stack));
            }
            level.playSound(null, soil.above(), SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1f, 1f);
            if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.thaumaturgictinkerer.infused_seeds.of", CropGenes.aspectName(aspect(stack)));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tendencies(stack).forEach((primal, amount) -> tooltip.accept(Component.translatable("tooltip.thaumaturgictinkerer.tendency",
                CropGenes.aspectName(Identifier.fromNamespaceAndPath("thaumaturge", primal)), amount).withStyle(ChatFormatting.GRAY)));
    }
}
