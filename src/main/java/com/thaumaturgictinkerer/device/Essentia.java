package com.thaumaturgictinkerer.device;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaTransport;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Small helpers for devices that drink essentia from neighbouring tubes and jars. */
public final class Essentia {
    private Essentia() {
    }

    /**
     * Takes one essentia matching {@code wanted} from any neighbour that can output to us and whose suction is below
     * ours. Thaumaturge tubes are pulled from, not pushed into. Returns the aspect taken, or null.
     */
    public static @Nullable Holder<IAspect> pull(Level level, BlockPos pos, Predicate<Holder<IAspect>> wanted, int suction) {
        for (Direction d : Direction.values()) {
            Direction face = d.getOpposite();
            IEssentiaTransport source = level.getCapability(EssentiaCapabilities.TRANSPORT, pos.relative(d), face);
            if (source == null || !source.canOutputTo(face) || source.getEssentiaAmount(face) <= 0
                    || source.getSuctionAmount(face) >= suction || suction < source.getMinimumSuction()) {
                continue;
            }
            Holder<IAspect> type = source.getEssentiaType(face);
            if (type != null && wanted.test(type) && source.takeEssentia(type, 1, face) > 0) {
                return type;
            }
        }
        return null;
    }

    /** An input-only endpoint that just advertises suction, so tubes route essentia towards the device. */
    public static IEssentiaTransport sink(java.util.function.IntSupplier suction) {
        return new IEssentiaTransport() {
            @Override
            public boolean isConnectable(Direction side) {
                return true;
            }

            @Override
            public boolean canInputFrom(Direction side) {
                return true;
            }

            @Override
            public boolean canOutputTo(Direction side) {
                return false;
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
                return suction.getAsInt();
            }

            @Override
            public int takeEssentia(Holder<IAspect> type, int amount, Direction side) {
                return 0;
            }

            @Override
            public int addEssentia(Holder<IAspect> type, int amount, Direction side) {
                return 0;
            }

            @Override
            public @Nullable Holder<IAspect> getEssentiaType(@Nullable Direction side) {
                return null;
            }

            @Override
            public int getEssentiaAmount(@Nullable Direction side) {
                return 0;
            }

            @Override
            public int getMinimumSuction() {
                return 0;
            }
        };
    }
}
