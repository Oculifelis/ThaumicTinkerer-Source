package com.thaumaturgictinkerer.kami;

import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.thaumaturgictinkerer.TTComponents;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Guarding and casting share a shield stack. The casting stance uses the native wand lifecycle. */
public final class CastingShieldItem extends ItemWand implements net.minecraft.world.item.Equipable {
    public CastingShieldItem(Properties properties) {
        super(properties);
    }

    @Override
    public net.minecraft.world.entity.EquipmentSlot getEquipmentSlot() {
        return net.minecraft.world.entity.EquipmentSlot.OFFHAND;
    }

    private static boolean casting(ItemStack stack) {
        return stack.getOrDefault(TTComponents.ACTIVE.get(), false);
    }

    private static Component stance(ItemStack stack) {
        return Component.translatable(casting(stack) ? "tooltip.thaumaturgictinkerer.shield.cast" : "tooltip.thaumaturgictinkerer.shield.guard");
    }

    public static void toggleStance(ItemStack stack, Player player) {
        if (player.isUsingItem()) return;
        stack.set(TTComponents.ACTIVE.get(), !casting(stack));
        player.displayClientMessage(stance(stack), true);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.thaumaturgictinkerer.casting_shield");
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (casting(stack)) return super.use(level, player, hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        return casting(stack) ? super.onItemUseFirst(stack, context) : InteractionResult.PASS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return casting(stack) ? super.getUseAnimation(stack) : UseAnim.BLOCK;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (casting(stack)) super.onUseTick(level, user, stack, remaining);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (casting(stack)) super.releaseUsing(stack, level, user, remaining);
    }

    @Override
    public boolean canPerformAction(ItemStack stack, net.neoforged.neoforge.common.ItemAbility ability) {
        return ability == net.neoforged.neoforge.common.ItemAbilities.SHIELD_BLOCK && !casting(stack)
                || super.canPerformAction(stack, ability);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(stance(stack));
        lines.add(Component.translatable("tooltip.thaumaturgictinkerer.shield.controls", Component.keybind("key.thaumaturge.misc_toggle")));
        super.appendHoverText(stack, context, lines, flag);
    }
}
