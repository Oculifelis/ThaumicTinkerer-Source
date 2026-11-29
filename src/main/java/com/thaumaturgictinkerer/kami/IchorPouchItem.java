package com.thaumaturgictinkerer.kami;

import net.minecraft.world.InteractionResultHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Ichor Pouch (TT ItemIchorPouch): 117 slots you carry in one hand. TT's pouch also fed foci to the wand; Thaumaturge's
 * focus switcher only reads its own (final) focus pouch, so this one is storage only.
 */
public class IchorPouchItem extends Item {
    public IchorPouchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return new InteractionResultHolder<>(use0(level, player, hand), player.getItemInHand(hand));
    }

    private InteractionResult use0(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack pouch = player.getItemInHand(hand);
            player.openMenu(new SimpleMenuProvider((id, inv, p) -> new IchorPouchMenu(id, inv, pouch), pouch.getHoverName()));
        }
        return InteractionResult.SUCCESS;
    }
}
