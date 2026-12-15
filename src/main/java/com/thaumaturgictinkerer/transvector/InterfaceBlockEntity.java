package com.thaumaturgictinkerer.transvector;

import com.thaumaturgictinkerer.TTKRegistry;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.ICapabilityInvalidationListener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapability;
import org.jspecify.annotations.Nullable;

/**
 * Transvector Interface (TT INTERFACE): every capability asked of it (items, fluids, energy, essentia) is answered by
 * the block it is bound to, up to 4 blocks away, as if you had touched that block from the same side.
 */
public class InterfaceBlockEntity extends TransvectorBlockEntity {
    private static final ThreadLocal<Integer> DEPTH = ThreadLocal.withInitial(() -> 0);

    private @Nullable BlockPos watched;
    // The level only keeps a weak reference to the listener.
    private @Nullable ICapabilityInvalidationListener listener;
    private boolean forwarding;

    private void watch(ServerLevel server, BlockPos to) {
        if (to.equals(watched)) {
            return;
        }
        watched = to;
        listener = new ICapabilityInvalidationListener() {
            @Override
            public boolean onInvalidate() {
                if (isRemoved() || level != server || listener != this) {
                    return false;
                }
                if (!to.equals(target())) {
                    watched = null;
                    listener = null;
                    return false;
                }
                if (!forwarding) {
                    forwarding = true;
                    try {
                        server.invalidateCapabilities(worldPosition);
                    } finally {
                        forwarding = false;
                    }
                }
                return true;
            }
        };
        server.registerCapabilityListener(to, listener);
    }

    @Override
    public void setRemoved() {
        watched = null;
        listener = null;
        super.setRemoved();
    }

    public InterfaceBlockEntity(BlockPos pos, BlockState state) {
        super(TTKRegistry.INTERFACE_BE.get(), pos, state);
    }

    @Override
    public int maxDistance() {
        return 4;
    }

    /** The bound block's capability; chains of interfaces stop after a few hops so a loop cannot recurse forever. */
    public <T> @Nullable T proxy(BlockCapability<T, @Nullable Direction> capability, @Nullable Direction side) {
        BlockPos to = target();
        if (level == null || to == null || worldPosition.equals(to) || DEPTH.get() > 4) {
            return null;
        }
        if (level instanceof ServerLevel server) {
            watch(server, to);
        }
        if (!level.isLoaded(to)) {
            return null;
        }
        DEPTH.set(DEPTH.get() + 1);
        try {
            return level.getCapability(capability, to, side);
        } finally {
            DEPTH.set(DEPTH.get() - 1);
        }
    }
}
