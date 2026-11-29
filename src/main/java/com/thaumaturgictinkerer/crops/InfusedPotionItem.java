package com.thaumaturgictinkerer.crops;

import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Potion of Aer, Ignis, Terra or Aqua (TT INFUSED_POTION): three minutes of its primal infusion. */
public class InfusedPotionItem extends Item {
    public static final int DURATION = 3600;
    private final Supplier<? extends Holder<MobEffect>> effect;

    public InfusedPotionItem(Properties properties, Supplier<? extends Holder<MobEffect>> effect) {
        super(properties);
        this.effect = effect;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide()) {
            entity.addEffect(new MobEffectInstance(effect.get(), DURATION));
        }
        if (entity instanceof net.minecraft.world.entity.player.Player player && player.getAbilities().instabuild) {
            return stack;
        }
        stack.shrink(1);
        if (stack.isEmpty()) {
            return new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE);
        }
        if (entity instanceof net.minecraft.world.entity.player.Player player
                && !player.getInventory().add(new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE))) {
            player.drop(new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE), false);
        }
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public net.minecraft.world.item.UseAnim getUseAnimation(ItemStack stack) {
        return net.minecraft.world.item.UseAnim.DRINK;
    }

    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, net.minecraft.world.entity.player.Player player,
                                                                      net.minecraft.world.InteractionHand hand) {
        return net.minecraft.world.item.ItemUtils.startUsingInstantly(level, player, hand);
    }
}
