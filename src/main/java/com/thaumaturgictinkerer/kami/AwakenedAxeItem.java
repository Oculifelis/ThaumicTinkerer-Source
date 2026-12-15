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

/** Awakened Ichorium Axe (TT ItemIchoriumAxeAdv): 5x5, or the whole tree; cuts leaves, wool and webs like shears. */
public class AwakenedAxeItem extends AxeItem implements AwakenedTools.Awakened {
    public AwakenedAxeItem(ToolMaterial material, float attackDamage, float attackSpeed, Properties properties) {
        super(material, attackDamage, attackSpeed, properties);
    }

    @Override
    public AwakenedTools.Kind kind() {
        return AwakenedTools.Kind.AXE;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (level instanceof net.minecraft.server.level.ServerLevel) {
                int impact = (stack.getOrDefault(KamiGear.AXE_IMPACT.get(), 0) + 1) % 4;
                stack.set(KamiGear.AXE_IMPACT.get(), impact);
                player.sendOverlayMessage(impactName(impact));
            }
            return InteractionResult.SUCCESS;
        }
        if (hand != InteractionHand.MAIN_HAND || player.hasData(KamiData.AXE_FLIGHT.get())) return InteractionResult.PASS;
        player.startUsingItem(hand);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown()) {
            if (context.getLevel() instanceof net.minecraft.server.level.ServerLevel) {
                AwakenedTools.cycle(context.getPlayer(), context.getItemInHand(), kind());
            }
            return InteractionResult.SUCCESS;
        }
        return super.useOn(context);
    }

    private static Component impactName(int impact) {
        return Component.translatable("tooltip.thaumaturgictinkerer.stormbreaker." + impact);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public net.minecraft.world.item.ItemUseAnimation getUseAnimation(ItemStack stack) {
        return net.minecraft.world.item.ItemUseAnimation.SPEAR;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        return user instanceof net.minecraft.server.level.ServerPlayer owner && level instanceof net.minecraft.server.level.ServerLevel server
                && AxeFlight.launch(owner, server, stack, getUseDuration(stack, user) - remaining);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        AwakenedTools.mined(stack, level, state, pos, miner, kind());
        return super.mineBlock(stack, level, state, pos, miner);
    }

    /** TT's awakened axe also cuts like shears. */
    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (state.is(net.minecraft.tags.BlockTags.LEAVES) || state.is(net.minecraft.world.level.block.Blocks.COBWEB)
                || state.is(net.minecraft.tags.BlockTags.WOOL)) {
            return 15f;
        }
        return super.getDestroySpeed(stack, state);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        AwakenedTools.tooltip(stack, kind(), lines);
        lines.accept(impactName(stack.getOrDefault(KamiGear.AXE_IMPACT.get(), 0)));
    }
}
