package com.thaumaturgictinkerer.device;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaItemStorage;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaStorage;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaTransport;
import com.leclowndu93150.thaumaturge.api.essentia.ItemEssentiaTransferResult;
import com.thaumaturgictinkerer.TTKRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

/**
 * Essentia Funnel (TT FUNNEL): holds a filled jar item and empties it, one essentia every few ticks, into the jar
 * directly below or the jar a hopper below points at. Tubes can also draw from it, so it doubles as a tap.
 */
public class FunnelBlockEntity extends DisplayBlockEntity {
    private final IEssentiaTransport transport = new Tap();
    private int ticks;

    public FunnelBlockEntity(BlockPos pos, BlockState state) {
        super(TTKRegistry.FUNNEL_BE.get(), pos, state);
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return stack.getCapability(EssentiaCapabilities.ITEM_STORAGE) != null;
    }

    @Override
    public net.minecraft.world.phys.Vec3 displayOffset() {
        return new net.minecraft.world.phys.Vec3(0.5, 0.75, 0.5);
    }

    @Override
    public float displayScale() {
        return 0.75f;
    }

    public IEssentiaTransport transport() {
        return transport;
    }

    private @Nullable IEssentiaItemStorage jar() {
        return held.isEmpty() ? null : held.getCapability(EssentiaCapabilities.ITEM_STORAGE);
    }

    private @Nullable AspectInstance contents() {
        IEssentiaItemStorage jar = jar();
        if (jar == null) {
            return null;
        }
        AspectList list = jar.contents();
        return list.isEmpty() ? null : list.entries().getFirst();
    }

    private int take(Holder<IAspect> aspect, int amount) {
        IEssentiaItemStorage jar = jar();
        if (jar == null) {
            return 0;
        }
        ItemEssentiaTransferResult result = jar.extract(aspect, amount);
        if (result.amountMoved() > 0) {
            setHeld(result.resultingStack());
        }
        return result.amountMoved();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FunnelBlockEntity be) {
        if (++be.ticks % 4 != 0) {
            return;
        }
        AspectInstance top = be.contents();
        if (top == null) {
            return;
        }
        BlockPos target = pos.below();
        Direction side = Direction.UP;
        BlockState below = level.getBlockState(target);
        if (below.getBlock() instanceof HopperBlock) {
            Direction facing = below.getValue(HopperBlock.FACING);
            target = target.relative(facing);
            side = facing.getOpposite();
        }
        IEssentiaStorage storage = level.getCapability(EssentiaCapabilities.STORAGE, target, side);
        if (storage == null) {
            return;
        }
        try (Transaction tx = Transaction.openRoot()) {
            if (storage.insert(top.aspect(), 1, tx) == 1 && be.take(top.aspect(), 1) == 1) {
                tx.commit();
            }
        }
    }

    /** Output-only tube endpoint over the held jar. */
    private final class Tap implements IEssentiaTransport {
        @Override
        public boolean isConnectable(Direction side) {
            return side != Direction.UP;
        }

        @Override
        public boolean canInputFrom(Direction side) {
            return false;
        }

        @Override
        public boolean canOutputTo(Direction side) {
            return side != Direction.UP;
        }

        @Override
        public void setSuction(@Nullable Holder<IAspect> type, int amount) {
        }

        @Override
        public @Nullable Holder<IAspect> getSuctionType(@Nullable Direction side) {
            return null;
        }

        @Override
        public int getSuctionAmount(@Nullable Direction side) {
            return 0;
        }

        @Override
        public int takeEssentia(Holder<IAspect> type, int amount, Direction side) {
            AspectInstance top = contents();
            return top == null || !top.aspect().equals(type) ? 0 : take(type, amount);
        }

        @Override
        public int addEssentia(Holder<IAspect> type, int amount, Direction side) {
            return 0;
        }

        @Override
        public @Nullable Holder<IAspect> getEssentiaType(@Nullable Direction side) {
            AspectInstance top = contents();
            return top == null ? null : top.aspect();
        }

        @Override
        public int getEssentiaAmount(@Nullable Direction side) {
            AspectInstance top = contents();
            return top == null ? 0 : top.amount();
        }

        @Override
        public int getMinimumSuction() {
            return 0;
        }
    }
}
