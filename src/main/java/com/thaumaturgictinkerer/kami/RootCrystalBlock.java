package com.thaumaturgictinkerer.kami;

import com.thaumaturgictinkerer.TTKRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Root Crystal (Kamitesque KT_ROOTCRYSTAL, "growing bedrock"). Placed on any face like an amethyst cluster;
 * while the block it grows from is bedrock, its block entity counts up and then turns it into raw bedrock,
 * which hardens into real bedrock. Anywhere else it is decorative.
 */
public class RootCrystalBlock extends AmethystClusterBlock implements EntityBlock {
    public RootCrystalBlock(Properties properties) {
        super(8, 4, properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RootCrystalBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || type != TTKRegistry.ROOT_CRYSTAL_BE.get() ? null
                : (BlockEntityTicker<T>) (BlockEntityTicker<RootCrystalBlockEntity>) RootCrystalBlockEntity::serverTick;
    }
}
