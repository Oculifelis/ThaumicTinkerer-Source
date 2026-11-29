package com.thaumaturgictinkerer.kami;

import net.minecraft.world.InteractionResultHolder;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Awakened Ichorium Shovel (TT ItemIchoriumShovelAdv): 5x5, or down through up to eight of the same block. */
public class AwakenedShovelItem extends ShovelItem implements AwakenedTools.Awakened {
    public AwakenedShovelItem(Tier material, float attackDamage, float attackSpeed, Properties properties) {
        super(material, properties.attributes(ShovelItem.createAttributes(material, attackDamage, attackSpeed)));
    }

    @Override
    public AwakenedTools.Kind kind() {
        return AwakenedTools.Kind.SHOVEL;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return new InteractionResultHolder<>(use0(level, player, hand), player.getItemInHand(hand));
    }

    private InteractionResult superUse(Level level, Player player, InteractionHand hand) {
        return super.use(level, player, hand).getResult();
    }

    private InteractionResult use0(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) {
            return superUse(level, player, hand);
        }
        AwakenedTools.cycle(player, player.getItemInHand(hand), kind());
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown()) {
            return use0(context.getLevel(), context.getPlayer(), context.getHand());
        }
        return super.useOn(context);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        AwakenedTools.mined(stack, level, state, pos, miner, kind());
        return super.mineBlock(stack, level, state, pos, miner);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        AwakenedTools.tooltip(stack, kind(), lines::add);
    }
}
