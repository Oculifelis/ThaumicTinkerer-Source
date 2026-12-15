package com.thaumaturgictinkerer.kami;

import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Guarding and casting share a shield stack. The casting stance uses the native wand lifecycle. */
public final class CastingShieldItem extends ItemWand {
    public CastingShieldItem(Properties properties) {
        super(properties.equippableUnswappable(EquipmentSlot.OFFHAND)
                .delayedComponent(DataComponents.BLOCKS_ATTACKS, registries -> new BlocksAttacks(
                        0.25F, 1.0F, List.of(new BlocksAttacks.DamageReduction(90.0F, Optional.empty(), 0.0F, 1.0F)),
                        new BlocksAttacks.ItemDamageFunction(3.0F, 1.0F, 1.0F),
                        Optional.of(registries.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
                        Optional.of(SoundEvents.SHIELD_BLOCK), Optional.of(SoundEvents.SHIELD_BREAK))));
    }

    private static boolean casting(ItemStack stack) {
        return !stack.has(DataComponents.BLOCKS_ATTACKS);
    }

    private static Component stance(ItemStack stack) {
        return Component.translatable(casting(stack) ? "tooltip.thaumaturgictinkerer.shield.cast" : "tooltip.thaumaturgictinkerer.shield.guard");
    }

    public static void toggleStance(ItemStack stack, Player player) {
        if (player.isUsingItem()) return;
        if (casting(stack)) {
            stack.set(DataComponents.BLOCKS_ATTACKS, stack.getItem().components().get(DataComponents.BLOCKS_ATTACKS));
        } else {
            stack.remove(DataComponents.BLOCKS_ATTACKS);
        }
        player.sendOverlayMessage(stance(stack));
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.thaumaturgictinkerer.casting_shield");
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (casting(stack)) return super.use(level, player, hand);
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        return casting(stack) ? super.onItemUseFirst(stack, context) : InteractionResult.PASS;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return casting(stack) ? super.getUseAnimation(stack) : ItemUseAnimation.BLOCK;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (casting(stack)) super.onUseTick(level, user, stack, remaining);
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        return casting(stack) && super.releaseUsing(stack, level, user, remaining);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(stance(stack));
        lines.accept(Component.translatable("tooltip.thaumaturgictinkerer.shield.controls", Component.keybind("key.thaumaturge.misc_toggle")));
        super.appendHoverText(stack, context, display, lines, flag);
    }
}
