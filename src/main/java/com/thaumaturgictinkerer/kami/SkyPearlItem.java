package com.thaumaturgictinkerer.kami;

import net.minecraft.world.InteractionResultHolder;
import java.util.List;
import com.thaumaturgictinkerer.TTKRegistry;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Sky Pearl (TT ItemSkyPearl): sneak-use it on a warp gate to bind it there, sneak-use it in the air to clear it. Bound pearls
 * go into another gate's slots to make destinations, or sit in the hotbar for the Focus of Recall.
 */
public class SkyPearlItem extends Item {
    public SkyPearlItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        if (player == null || !player.isShiftKeyDown() || !level.getBlockState(context.getClickedPos()).is(TTKRegistry.WARP_GATE.get())) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            ItemStack pearl = context.getItemInHand();
            String message = "message.thaumaturgictinkerer.sky_pearl.already_bound";
            if (!pearl.has(KamiGear.GATE_LINK.get())) {
                pearl.set(KamiGear.GATE_LINK.get(), GlobalPos.of(level.dimension(), context.getClickedPos()));
                message = "message.thaumaturgictinkerer.sky_pearl.bound";
            }
            player.displayClientMessage(Component.translatable(message), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return new InteractionResultHolder<>(use0(level, player, hand), player.getItemInHand(hand));
    }

    private InteractionResult use0(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        GlobalPos gate = stack.get(KamiGear.GATE_LINK.get());
        if (!player.isShiftKeyDown() && gate != null) {
            if (player instanceof net.minecraft.server.level.ServerPlayer sp) GatePassage.enter(sp, gate);
            return InteractionResult.SUCCESS;
        }
        if (gate == null) {
            return InteractionResult.PASS;
        }
        stack.remove(KamiGear.GATE_LINK.get());
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(KamiGear.GATE_LINK.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        GlobalPos link = stack.get(KamiGear.GATE_LINK.get());
        if (link != null) {
            lines.add(Component.translatable("tooltip.thaumaturgictinkerer.sky_pearl", link.pos().getX(), link.pos().getY(), link.pos().getZ(),
                    link.dimension().location().toString()).withStyle(ChatFormatting.GRAY));
        }
    }
}
