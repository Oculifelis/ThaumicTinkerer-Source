package com.thaumaturgictinkerer.device;

import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jspecify.annotations.Nullable;

/**
 * A full-cube device whose block entity does the work (relay, mobilizer, tablet, placer, analyzer). Devices that
 * act on the block in front of them get a FACING property, set from the face they were placed against.
 */
public class DeviceBlock<T extends DisplayBlockEntity> extends DisplayBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    private final Supplier<BlockEntityType<T>> type;
    private final @Nullable BlockEntityTicker<T> ticker;
    private final boolean facing;

    public DeviceBlock(Properties properties, Supplier<BlockEntityType<T>> type, @Nullable BlockEntityTicker<T> ticker, boolean facing) {
        super(properties);
        this.type = type;
        this.ticker = ticker;
        this.facing = facing;
        if (facing) {
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new DeviceBlock<>(p, type, ticker, facing));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, facing ? context.getNearestLookingDirection().getOpposite() : Direction.NORTH);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof DisplayBlockEntity be ? be.comparatorSignal() : 0;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return type.get().create(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <E extends BlockEntity> @Nullable BlockEntityTicker<E> getTicker(Level level, BlockState state, BlockEntityType<E> type) {
        return level.isClientSide() || ticker == null || type != this.type.get() ? null : (BlockEntityTicker<E>) ticker;
    }
}
