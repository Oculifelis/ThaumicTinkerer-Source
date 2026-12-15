package com.thaumaturgictinkerer.magnet;

import com.mojang.serialization.MapCodec;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.device.DisplayBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Sneak-use with an empty hand flips the polarity (and, on the Mob Magnet, adults/young); plain use takes the mould. */
public class MagnetBlock extends DisplayBlock {
    public static final MapCodec<MagnetBlock> CODEC = simpleCodec(MagnetBlock::new);
    public static final BooleanProperty PUSH = BooleanProperty.create("push");
    public static final BooleanProperty YOUNG = BooleanProperty.create("young");
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

    public MagnetBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PUSH, false).setValue(YOUNG, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PUSH, YOUNG);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isSecondaryUseActive()) {
            if (state.is(TTKRegistry.MAGNET.get()) && player.getMainHandItem().isEmpty()
                    && level.getBlockEntity(pos) instanceof MagnetBlockEntity magnet) {
                if (!level.isClientSide()) {
                    player.openMenu(new net.minecraft.world.SimpleMenuProvider(
                            (id, inventory, user) -> new MagnetFilterMenu(id, inventory, magnet),
                            Component.translatable("menu.thaumaturgictinkerer.filter")));
                }
                return InteractionResult.SUCCESS;
            }
            return super.useWithoutItem(state, level, pos, player, hit);
        }
        if (!level.isClientSide()) {
            boolean mobs = state.is(TTKRegistry.MOB_MAGNET.get());
            int mode = (state.getValue(PUSH) ? 1 : 0) + (state.getValue(YOUNG) ? 2 : 0);
            mode = (mode + 1) % (mobs ? 4 : 2);
            BlockState next = state.setValue(PUSH, (mode & 1) != 0).setValue(YOUNG, (mode & 2) != 0);
            level.setBlockAndUpdate(pos, next);
            level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 1f, next.getValue(PUSH) ? 0.6f : 1f);
            String key = "message.thaumaturgictinkerer.magnet." + (next.getValue(PUSH) ? "push" : "pull")
                    + (mobs ? (next.getValue(YOUNG) ? "_young" : "_adults") : "");
            player.displayClientMessage(Component.translatable(key), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MagnetBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || (type != TTKRegistry.MAGNET_BE.get() && type != TTKRegistry.MOB_MAGNET_BE.get()) ? null
                : (BlockEntityTicker<T>) (BlockEntityTicker<MagnetBlockEntity>) MagnetBlockEntity::serverTick;
    }
}
