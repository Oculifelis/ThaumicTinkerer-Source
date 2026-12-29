package com.thaumaturgictinkerer.device;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import com.thaumaturgictinkerer.compat.ValueInput;
import com.thaumaturgictinkerer.compat.ValueOutput;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

/** A block entity holding one item that it shows on top of itself and syncs to clients (funnel, repairer, ...). */
public abstract class DisplayBlockEntity extends BlockEntity {
    protected ItemStack held = ItemStack.EMPTY;

    protected DisplayBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public ItemStack held() {
        return held;
    }

    public void setHeld(ItemStack stack) {
        held = stack;
        sync();
    }

    public abstract boolean accepts(ItemStack stack);

    /** Which of TT's device GUIs plain use opens, or null for none. */
    @Nullable public DeviceMenu.Kind menuKind() {
        return null;
    }

    /** How many of an item one right-click puts in. */
    public int insertLimit() {
        return 1;
    }

    /** What a comparator next to the device reads. */
    public int comparatorSignal() {
        return 0;
    }

    /** Where the item floats, in block coordinates, and how big it is drawn. */
    public Vec3 displayOffset() {
        return new Vec3(0.5, 1.15, 0.5);
    }

    public float displayScale() {
        return 0.5f;
    }

    protected void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !held.isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, held);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag ttTag, HolderLookup.Provider ttRegs) {
        super.loadAdditional(ttTag, ttRegs);
        ValueInput input = new ValueInput(ttTag, ttRegs);
        held = input.read("item", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    protected void saveAdditional(CompoundTag ttTag, HolderLookup.Provider ttRegs) {
        super.saveAdditional(ttTag, ttRegs);
        ValueOutput output = new ValueOutput(ttTag, ttRegs);
        output.store("item", ItemStack.OPTIONAL_CODEC, held);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
