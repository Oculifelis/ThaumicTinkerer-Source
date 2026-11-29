package com.thaumaturgictinkerer.mobilizer;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.device.DisplayBlockEntity;
import com.thaumaturgictinkerer.transvector.Linkable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import com.thaumaturgictinkerer.compat.ValueInput;
import com.thaumaturgictinkerer.compat.ValueOutput;
import javax.annotation.Nullable;

/**
 * Levitational Locomotive Relay (TT LEVITATOR_RELAY): bound with the Connector to a second relay on the same level
 * and in a straight line (up to 32 blocks), the pair marks a track for a Mobilizer.
 */
public class RelayBlockEntity extends DisplayBlockEntity implements Linkable {
    public static final int MAX_TRACK = 32;
    private @Nullable BlockPos partner;

    public RelayBlockEntity(BlockPos pos, BlockState state) {
        super(TTKRegistry.RELAY_BE.get(), pos, state);
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return false;
    }

    public @Nullable BlockPos partner() {
        if (partner == null || level == null || !(level.getBlockEntity(partner) instanceof RelayBlockEntity other)
                || !worldPosition.equals(other.partner)) {
            return null;
        }
        return partner;
    }

    static boolean aligned(BlockPos a, BlockPos b) {
        return a.getY() == b.getY() && (a.getX() == b.getX()) != (a.getZ() == b.getZ()) && a.distManhattan(b) <= MAX_TRACK;
    }

    @Override
    public @Nullable Component link(BlockPos to) {
        if (level == null || !aligned(worldPosition, to) || !(level.getBlockEntity(to) instanceof RelayBlockEntity other)) {
            return null;
        }
        partner = to;
        other.partner = worldPosition;
        sync();
        other.sync();
        return Component.translatable("message.thaumaturgictinkerer.relay.linked", worldPosition.distManhattan(to));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RelayBlockEntity be) {
        BlockPos other = be.partner();
        if (other == null || level.getGameTime() % 10 != 0 || !(level instanceof ServerLevel server)) {
            return;
        }
        // A spark travels the track, as in TC4.
        double t = (level.getGameTime() % 40) / 40.0;
        server.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5 + (other.getX() - pos.getX()) * t, pos.getY() + 0.5,
                pos.getZ() + 0.5 + (other.getZ() - pos.getZ()) * t, 1, 0, 0, 0, 0);
    }

    @Override
    protected void loadAdditional(CompoundTag ttTag, HolderLookup.Provider ttRegs) {
        super.loadAdditional(ttTag, ttRegs);
        ValueInput input = new ValueInput(ttTag, ttRegs);
        partner = input.read("partner", BlockPos.CODEC).orElse(null);
    }

    @Override
    protected void saveAdditional(CompoundTag ttTag, HolderLookup.Provider ttRegs) {
        super.saveAdditional(ttTag, ttRegs);
        ValueOutput output = new ValueOutput(ttTag, ttRegs);
        output.storeNullable("partner", BlockPos.CODEC, partner);
    }
}
