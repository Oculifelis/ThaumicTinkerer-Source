package com.thaumaturgictinkerer.enchant;

import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.mojang.serialization.MapCodec;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.device.DisplayBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import javax.annotation.Nullable;

/** The Osmotic Enchanter: a low table. A wand click starts the enchanting; see {@link EnchanterBlockEntity}. */
public class EnchanterBlock extends DisplayBlock {
    public static final MapCodec<EnchanterBlock> CODEC = simpleCodec(EnchanterBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0, 0, 0, 16, 6, 16),
            Block.box(3, 6, 3, 13, 8, 13),
            Block.box(0, 6, 0, 3, 12, 3), Block.box(13, 6, 0, 16, 12, 3),
            Block.box(0, 6, 13, 3, 12, 16), Block.box(13, 6, 13, 16, 12, 16),
            Block.box(6, 9, 6, 10, 14, 10));

    public EnchanterBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSecondaryUseActive() && player.getMainHandItem().isEmpty()
                && level.getBlockEntity(pos) instanceof EnchanterBlockEntity enchanter) {
            if (!level.isClientSide()) {
                player.openMenu(new net.minecraft.world.SimpleMenuProvider(
                        (id, inventory, user) -> new EnchantmentChoiceMenu(id, inventory, enchanter),
                        net.minecraft.network.chat.Component.translatable("menu.thaumaturgictinkerer.enchanter")));
            }
            return InteractionResult.SUCCESS;
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof ItemWand && level.getBlockEntity(pos) instanceof EnchanterBlockEntity be) {
            be.start(player, stack);
            return net.minecraft.world.ItemInteractionResult.SUCCESS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EnchanterBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || type != TTKRegistry.ENCHANTER_BE.get() ? null
                : (BlockEntityTicker<T>) (BlockEntityTicker<EnchanterBlockEntity>) EnchanterBlockEntity::serverTick;
    }
}
