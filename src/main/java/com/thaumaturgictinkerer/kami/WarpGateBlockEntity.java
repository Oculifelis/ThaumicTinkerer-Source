package com.thaumaturgictinkerer.kami;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import com.thaumaturgictinkerer.TTKRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.thaumaturgictinkerer.compat.ValueInput;
import com.thaumaturgictinkerer.compat.ValueOutput;

/** Warp Gate (TT TileWarpGate): ten bound Sky Pearls as destinations, and a lock that refuses arrivals. */
public class WarpGateBlockEntity extends BlockEntity {
    public static final int SLOTS = 10;

    public final SimpleContainer pearls = new SimpleContainer(SLOTS) {
        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return isPearl(stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            WarpGateBlockEntity.this.setChanged();
        }
    };
    private boolean locked;

    public WarpGateBlockEntity(BlockPos pos, BlockState state) {
        super(TTKRegistry.WARP_GATE_BE.get(), pos, state);
    }

    public static boolean isPearl(ItemStack stack) {
        return stack.is(TTKRegistry.SKY_PEARL.get()) && stack.has(KamiGear.GATE_LINK.get());
    }

    public static boolean acceptsArrival(ServerLevel level, GlobalPos link) {
        return link.dimension().equals(level.dimension()) && level.getBlockEntity(link.pos()) instanceof WarpGateBlockEntity gate
                && !gate.locked();
    }

    public boolean locked() {
        return locked;
    }

    public void toggleLock() {
        locked = !locked;
        setChanged();
    }

    public GlobalPos destination(int slot) {
        ItemStack stack = pearls.getItem(slot);
        return isPearl(stack) ? stack.get(KamiGear.GATE_LINK.get()) : null;
    }

    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) {
            Containers.dropContents(level, pos, pearls);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag ttTag, HolderLookup.Provider ttRegs) {
        super.loadAdditional(ttTag, ttRegs);
        ValueInput input = new ValueInput(ttTag, ttRegs);
        pearls.clearContent();
        for (int i = 0; i < SLOTS; i++) {
            pearls.setItem(i, input.read("pearl_" + i, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
        locked = input.getBooleanOr("locked", false);
    }

    @Override
    protected void saveAdditional(CompoundTag ttTag, HolderLookup.Provider ttRegs) {
        super.saveAdditional(ttTag, ttRegs);
        ValueOutput output = new ValueOutput(ttTag, ttRegs);
        for (int i = 0; i < SLOTS; i++) {
            output.store("pearl_" + i, ItemStack.OPTIONAL_CODEC, pearls.getItem(i));
        }
        output.putBoolean("locked", locked);
    }
}
