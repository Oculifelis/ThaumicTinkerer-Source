package com.thaumaturgictinkerer.kami;

import net.minecraft.world.InteractionResultHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Unstable Phial: a charged phial shaken loose in the crucible. Use it to go to its dimension at once, or home from there. */
public class UnstablePhialItem extends Item {
    private final DimensionHop.Kind kind;

    public UnstablePhialItem(Properties properties, DimensionHop.Kind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return new InteractionResultHolder<>(use0(level, player, hand), player.getItemInHand(hand));
    }

    private InteractionResult use0(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = player.getItemInHand(hand);
        server.playSound(null, player.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.4f, 1f);
        if (!player.hasInfiniteMaterials()) {
            stack.shrink(1);
        }
        player.setPortalCooldown(0);
        DimensionHop.travel(player, kind);
        return InteractionResult.SUCCESS;
    }
}
