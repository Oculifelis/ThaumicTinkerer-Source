package com.thaumaturgictinkerer.kami;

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
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Awakened Ichorium Shovel (TT ItemIchoriumShovelAdv): 5x5, or down through up to eight of the same block. */
public class AwakenedShovelItem extends ShovelItem implements AwakenedTools.Awakened {
    public AwakenedShovelItem(ToolMaterial material, float attackDamage, float attackSpeed, Properties properties) {
        super(material, attackDamage, attackSpeed, properties);
    }

    @Override
    public AwakenedTools.Kind kind() {
        return AwakenedTools.Kind.SHOVEL;
    }

    @Override
    public InteractionResult use(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        return AwakenedArts.use(player, hand, AwakenedArts.Art.SHOVEL);
    }

    @Override
    public void onUseTick(net.minecraft.world.level.Level level, net.minecraft.world.entity.LivingEntity user, ItemStack stack, int remaining) {
        AwakenedArts.preview(stack, user, getUseDuration(stack, user) - remaining, AwakenedArts.Art.SHOVEL);
    }

    @Override
    public int getUseDuration(ItemStack stack, net.minecraft.world.entity.LivingEntity user) { return 72000; }

    @Override
    public net.minecraft.world.item.ItemUseAnimation getUseAnimation(ItemStack stack) { return net.minecraft.world.item.ItemUseAnimation.BOW; }

    @Override
    public boolean releaseUsing(ItemStack stack, net.minecraft.world.level.Level level, net.minecraft.world.entity.LivingEntity user, int remaining) {
        return AwakenedArts.release(stack, user, getUseDuration(stack,user) - remaining, AwakenedArts.Art.SHOVEL);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown()) {
            if (context.getLevel() instanceof net.minecraft.server.level.ServerLevel) AwakenedTools.cycle(context.getPlayer(), context.getItemInHand(), kind());
            return InteractionResult.SUCCESS;
        }
        return super.useOn(context);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        AwakenedTools.mined(stack, level, state, pos, miner, kind());
        return super.mineBlock(stack, level, state, pos, miner);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        AwakenedTools.tooltip(stack, kind(), lines);
        lines.accept(AwakenedArts.label(stack, AwakenedArts.Art.SHOVEL));
    }
}
