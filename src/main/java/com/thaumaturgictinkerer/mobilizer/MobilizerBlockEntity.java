package com.thaumaturgictinkerer.mobilizer;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.device.BlockMover;
import com.thaumaturgictinkerer.device.DisplayBlockEntity;
import com.thaumaturgictinkerer.transvector.DislocatorBlockEntity;
import com.thaumaturgictinkerer.transvector.Linkable;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import com.thaumaturgictinkerer.compat.ValueInput;
import com.thaumaturgictinkerer.compat.ValueOutput;
import javax.annotation.Nullable;

/**
 * Mobilization Levitator (TT LEVITATOR_LOCOMOTIVE). Bound to a relay of a linked pair, it travels along the line
 * between them one block every five seconds, carrying the block on top of it (and anyone standing there), and turns
 * back at either relay or when something is in the way. A redstone signal holds it still.
 */
public class MobilizerBlockEntity extends DisplayBlockEntity implements Linkable {
    private static final int STEP_TICKS = 100;
    private @Nullable BlockPos relayA;
    private @Nullable BlockPos relayB;
    private Direction heading = Direction.NORTH;

    public MobilizerBlockEntity(BlockPos pos, BlockState state) {
        super(TTKRegistry.MOBILIZER_BE.get(), pos, state);
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return false;
    }

    @Override
    public @Nullable Component link(BlockPos to) {
        if (level == null || !(level.getBlockEntity(to) instanceof RelayBlockEntity relay) || relay.partner() == null) {
            return null;
        }
        BlockPos other = relay.partner();
        if (to.getY() != worldPosition.getY() || !between(to, other, worldPosition)) {
            return null;
        }
        relayA = to;
        relayB = other;
        heading = Direction.getNearest(other.getX() - to.getX(), 0, other.getZ() - to.getZ());
        sync();
        return Component.translatable("message.thaumaturgictinkerer.mobilizer.linked");
    }

    /** Strictly between the two relays, on their line. */
    private static boolean between(BlockPos a, BlockPos b, BlockPos p) {
        if (a.getX() == b.getX()) {
            return p.getX() == a.getX() && p.getZ() > Math.min(a.getZ(), b.getZ()) && p.getZ() < Math.max(a.getZ(), b.getZ());
        }
        return p.getZ() == a.getZ() && p.getX() > Math.min(a.getX(), b.getX()) && p.getX() < Math.max(a.getX(), b.getX());
    }

    private boolean onTrack() {
        // An unloaded relay chunk stops the mobilizer instead of loading that chunk.
        return relayA != null && relayB != null && level != null && level.isLoaded(relayA) && level.isLoaded(relayB)
                && level.getBlockEntity(relayA) instanceof RelayBlockEntity r
                && relayB.equals(r.partner());
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MobilizerBlockEntity be) {
        if (level.getGameTime() % STEP_TICKS != 0 || !be.onTrack() || level.hasNeighborSignal(pos)
                || !(level instanceof ServerLevel server)) {
            return;
        }
        BlockPos cargoAt = pos.above();
        BlockState load = level.getBlockState(cargoAt);
        boolean carry = !load.isAir();
        if (carry && DislocatorBlockEntity.isImmovable(server, cargoAt, load)) {
            return;
        }
        List<Entity> riders = level.getEntitiesOfClass(Entity.class, new AABB(cargoAt).expandTowards(0, 1, 0));
        BlockPos next = pos.relative(be.heading);
        if (!be.canMove(server, next, carry, riders)) {
            Direction reverse = be.heading.getOpposite();
            next = pos.relative(reverse);
            if (!be.canMove(server, next, carry, riders)) {
                return;
            }
            be.heading = reverse;
            be.setChanged();
        }
        BlockMover self = BlockMover.take(server, pos);
        BlockMover cargo = carry ? BlockMover.take(server, cargoAt) : null;
        if (cargo != null) {
            BlockMover.clear(server, cargoAt);
        }
        BlockMover.clear(server, pos);
        self.placeAt(server, next);
        if (cargo != null) {
            cargo.placeAt(server, next.above());
        }
        int dx = next.getX() - pos.getX();
        int dz = next.getZ() - pos.getZ();
        riders.forEach(e -> e.teleportTo(e.getX() + dx, e.getY(), e.getZ() + dz));
        level.playSound(null, next, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.4f, 1.3f);
    }

    private boolean canMove(ServerLevel level, BlockPos next, boolean carry, List<Entity> riders) {
        if (!between(relayA, relayB, next) || !level.getBlockState(next).canBeReplaced()
                || (carry && !level.getBlockState(next.above()).canBeReplaced())) {
            return false;
        }
        int dx = next.getX() - worldPosition.getX();
        int dz = next.getZ() - worldPosition.getZ();
        for (Entity rider : riders) {
            if (level.getBlockCollisions(rider, rider.getBoundingBox().move(dx, 0, dz)).iterator().hasNext()) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected void loadAdditional(CompoundTag ttTag, HolderLookup.Provider ttRegs) {
        super.loadAdditional(ttTag, ttRegs);
        ValueInput input = new ValueInput(ttTag, ttRegs);
        relayA = input.read("relay_a", BlockPos.CODEC).orElse(null);
        relayB = input.read("relay_b", BlockPos.CODEC).orElse(null);
        heading = Direction.from3DDataValue(input.getIntOr("heading", 2));
    }

    @Override
    protected void saveAdditional(CompoundTag ttTag, HolderLookup.Provider ttRegs) {
        super.saveAdditional(ttTag, ttRegs);
        ValueOutput output = new ValueOutput(ttTag, ttRegs);
        output.storeNullable("relay_a", BlockPos.CODEC, relayA);
        output.storeNullable("relay_b", BlockPos.CODEC, relayB);
        output.putInt("heading", heading.get3DDataValue());
    }
}
