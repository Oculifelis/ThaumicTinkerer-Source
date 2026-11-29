package com.thaumaturgictinkerer.magnet;

import net.minecraft.world.InteractionResultHolder;
import java.util.List;
import com.thaumaturgictinkerer.TTComponents;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Soul Mould (TT ItemSoulMould): pressed against a creature it remembers its kind; sneak-use in the air wipes it. */
public class SoulMouldItem extends Item {
    public SoulMouldItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof Player) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide()) {
            player.getItemInHand(hand).set(TTComponents.SOUL_PATTERN.get(), target.getType());
            player.displayClientMessage(Component.translatable("message.thaumaturgictinkerer.soul_mould.set", target.getType().getDescription()), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return new InteractionResultHolder<>(use0(level, player, hand), player.getItemInHand(hand));
    }

    private InteractionResult use0(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive() && stack.has(TTComponents.SOUL_PATTERN.get())) {
            stack.remove(TTComponents.SOUL_PATTERN.get());
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
                                TooltipFlag flag) {
        EntityType<?> type = stack.get(TTComponents.SOUL_PATTERN.get());
        tooltip.add(type == null ? Component.translatable("tooltip.thaumaturgictinkerer.soul_mould.blank").withStyle(ChatFormatting.GRAY)
                : type.getDescription().copy().withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
