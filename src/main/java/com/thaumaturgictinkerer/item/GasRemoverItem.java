package com.thaumaturgictinkerer.item;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionResultHolder;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import com.thaumaturgictinkerer.block.GasBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Fume Dissipator: sneak-use clears gas around the player. Keeps TC4's box of -3 to +2 on each axis around the
 * player's block (the original loop stops one short on the positive side).
 */
public class GasRemoverItem extends Item {
    public GasRemoverItem(Item.Properties properties) {
        super(properties);
    }

    /** Clears the gas in TT's box around {@code center}; returns how many gas blocks went. Also the turtle upgrade's dig. */
    public static int clear(ServerLevel server, BlockPos center) {
        int cleared = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-3, -3, -3), center.offset(2, 2, 2))) {
            if (server.getBlockState(pos).getBlock() instanceof GasBlock gas) {
                gas.puff(server, pos);
                server.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                cleared++;
            }
        }
        return cleared;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return new InteractionResultHolder<>(use0(level, player, hand), player.getItemInHand(hand));
    }

    private InteractionResult use0(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            clear(server, player.blockPosition());
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), TTSounds.WAND.get(), SoundSource.PLAYERS, 0.2f, 1f);
        return InteractionResult.SUCCESS;
    }
}
