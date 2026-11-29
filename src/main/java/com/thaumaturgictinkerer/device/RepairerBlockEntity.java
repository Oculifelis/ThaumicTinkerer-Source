package com.thaumaturgictinkerer.device;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaTransport;
import com.thaumaturgictinkerer.TTDataMaps;
import com.thaumaturgictinkerer.TTKRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Tool Repairer (TT REPAIRER): every half second, draws one essentia from a neighbouring tube or jar and mends the
 * held item by that aspect's {@code thaumaturgictinkerer:repair_value}.
 */
public class RepairerBlockEntity extends DisplayBlockEntity {
    private final IEssentiaTransport sink = Essentia.sink(() -> needsRepair() ? 64 : 0);
    private int ticks;

    public RepairerBlockEntity(BlockPos pos, BlockState state) {
        super(TTKRegistry.REPAIRER_BE.get(), pos, state);
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return stack.isDamageableItem();
    }

    @Override
    public Vec3 displayOffset() {
        return new Vec3(0.5, 0.45, 0.5);
    }

    public IEssentiaTransport sink() {
        return sink;
    }

    private boolean needsRepair() {
        return !held.isEmpty() && held.isDamaged();
    }

    private static int value(Holder<IAspect> aspect) {
        Integer v = aspect.getData(TTDataMaps.REPAIR_VALUE);
        return v == null ? 0 : v;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RepairerBlockEntity be) {
        if (++be.ticks % 10 != 0 || !be.needsRepair()) {
            return;
        }
        Holder<IAspect> took = Essentia.pull(level, pos, a -> value(a) > 0, 64);
        if (took == null) {
            return;
        }
        ItemStack stack = be.held.copy();
        stack.setDamageValue(Math.max(0, stack.getDamageValue() - value(took)));
        be.setHeld(stack);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5,
                    3, 0.25, 0.2, 0.25, 0);
        }
    }
}
