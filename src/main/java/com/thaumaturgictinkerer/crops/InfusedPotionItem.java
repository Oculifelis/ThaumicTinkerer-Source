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
        return super.finishUsingItem(stack, level, entity);
    }
}
