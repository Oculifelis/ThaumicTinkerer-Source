package com.thaumaturgictinkerer.item;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionResultHolder;
import com.thaumaturgictinkerer.block.GasBlock;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** A phial of gas: using it releases the gas at head height (TC4 ItemGas). The phial is used up either way. */
public class GasItem extends Item {
    private final Supplier<? extends GasBlock> gas;

    public GasItem(Item.Properties properties, Supplier<? extends GasBlock> gas) {
        super(properties);
        this.gas = gas;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return new InteractionResultHolder<>(use0(level, player, hand), player.getItemInHand(hand));
    }

    private InteractionResult use0(Level level, Player player, InteractionHand hand) {
        BlockPos pos = player.blockPosition().above();
        player.getItemInHand(hand).consume(1, player);
        level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS,
                0.5f, 0.4f / (level.getRandom().nextFloat() * 0.4f + 0.8f));
        if (!level.isClientSide() && level.getBlockState(pos).isAir()) {
            gas.get().release(level, pos, GasBlock.RELEASE_LEVEL);
        }
        return InteractionResult.SUCCESS;
    }
}
