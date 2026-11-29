package com.thaumaturgictinkerer.transvector;

import com.thaumaturgictinkerer.device.DisplayBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** A Transvector: bound by the Connector to one block within {@link #maxDistance()} on every axis. */
public abstract class TransvectorBlockEntity extends DisplayBlockEntity implements Linkable {
    protected @Nullable BlockPos target;

    protected TransvectorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public abstract int maxDistance();

    @Override
    public boolean accepts(ItemStack stack) {
        return false;
    }

    public @Nullable BlockPos target() {
        if (target != null && (Math.abs(target.getX() - worldPosition.getX()) > maxDistance()
                || Math.abs(target.getY() - worldPosition.getY()) > maxDistance()
                || Math.abs(target.getZ() - worldPosition.getZ()) > maxDistance())) {
            return null;
        }
        return target;
    }

    @Override
    public @Nullable Component link(BlockPos to) {
        BlockPos old = target;
        target = to;
        if (target() == null) {
            target = old;
            return null;
        }
        sync();
        if (level != null) {
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            level.invalidateCapabilities(worldPosition);
        }
        return Component.translatable("message.thaumaturgictinkerer.connector.linked", to.getX(), to.getY(), to.getZ());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        target = input.read("target", BlockPos.CODEC).orElse(null);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("target", BlockPos.CODEC, target);
    }
}
