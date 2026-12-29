package com.thaumaturgictinkerer.device;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** A block lifted out of the world with its block entity saved, to be set down elsewhere (Dislocator, Mobilizer). */
public record BlockMover(BlockState state, @Nullable CompoundTag data) {
    public static final Codec<BlockMover> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockState.CODEC.fieldOf("state").forGetter(BlockMover::state),
            CompoundTag.CODEC.optionalFieldOf("data").forGetter(m -> Optional.ofNullable(m.data()))
    ).apply(i, (state, data) -> new BlockMover(state, data.orElse(null))));

    public static BlockMover take(ServerLevel level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        return new BlockMover(level.getBlockState(pos), be == null ? null : be.saveWithFullMetadata(level.registryAccess()));
    }

    private static final int MOVE_FLAGS = Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_KNOWN_SHAPE;

    public boolean placeAt(ServerLevel level, BlockPos pos) {
        BlockState oldState = level.getBlockState(pos);
        BlockEntity moved = loadEntity(level, pos);
        if ((data != null && moved == null) || !write(level, pos, oldState, state, moved)) {
            return false;
        }
        finishPlacement(level, pos, oldState);
        return true;
    }

    /** True while a swap is between lifting and setting down its two blocks. */
    private static boolean swapping;

    /** A pulse that arrives now must wait: both ends of a swap may be empty. */
    public static boolean swapping() {
        return swapping;
    }

    public static boolean swap(ServerLevel level, BlockPos first, BlockPos second) {
        if (swapping || first.equals(second) || !writable(level, first) || !writable(level, second)) {
            return false;
        }
        BlockMover a = take(level, first);
        BlockMover b = take(level, second);
        BlockEntity intoFirst = b.loadEntity(level, first);
        BlockEntity intoSecond = a.loadEntity(level, second);
        if ((b.data != null && intoFirst == null) || (a.data != null && intoSecond == null)) {
            return false;
        }
        boolean moved;
        swapping = true;
        try {
            moved = a.state == b.state
                    ? write(level, first, a.state, b.state, intoFirst) && write(level, second, b.state, a.state, intoSecond)
                    : exchange(level, first, a.state, intoFirst, second, b.state, intoSecond);
        } finally {
            swapping = false;
        }
        if (moved) {
            finishPlacement(level, first, a.state);
            finishPlacement(level, second, b.state);
        }
        return moved;
    }

    private static boolean writable(ServerLevel level, BlockPos pos) {
        return level.isInWorldBounds(pos) && !level.isDebug() && level.isLoaded(pos);
    }

    /**
     * Empties both ends before filling either. A block that reacts to being placed (redstone wire) would otherwise
     * update the other end while its copy is already on the way, and that end would drop as an item as well.
     */
    private static boolean exchange(ServerLevel level, BlockPos first, BlockState a, @Nullable BlockEntity intoFirst,
                                    BlockPos second, BlockState b, @Nullable BlockEntity intoSecond) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockEntity originalFirst = level.getBlockEntity(first);
        BlockEntity originalSecond = level.getBlockEntity(second);
        if (!write(level, first, a, air, null)) {
            return false;
        }
        // If lifting the first block already changed the second, the copy of the second is stale.
        if (level.getBlockState(second) != b || !write(level, second, b, air, null)) {
            restore(level, first, a, originalFirst);
            return false;
        }
        if (!write(level, first, level.getBlockState(first), b, intoFirst)) {
            restore(level, first, a, originalFirst);
            restore(level, second, b, originalSecond);
            return false;
        }
        if (!write(level, second, level.getBlockState(second), a, intoSecond)) {
            // Only put the second block back if it is still where it was moved to.
            boolean present = level.getBlockState(first).is(b.getBlock());
            restore(level, first, a, originalFirst);
            if (present) {
                restore(level, second, b, originalSecond);
            }
            return false;
        }
        return true;
    }

    private static void restore(ServerLevel level, BlockPos pos, BlockState state, @Nullable BlockEntity entity) {
        if (!write(level, pos, level.getBlockState(pos), state, entity)) {
            ThaumaturgicTinkerer.LOG.error("Could not restore {} at {} after a rejected Dislocator swap", state, pos);
        }
    }

    private @Nullable BlockEntity loadEntity(ServerLevel level, BlockPos pos) {
        return data == null ? null : BlockEntity.loadStatic(pos, state, data, level.registryAccess());
    }

    private static boolean write(ServerLevel level, BlockPos pos, BlockState oldState, BlockState newState,
                                 @Nullable BlockEntity moved) {
        if (oldState == newState && (!level.isInWorldBounds(pos) || level.isDebug())) {
            return false;
        }
        BlockEntity previous = level.getBlockEntity(pos);
        if (previous != null && (oldState != newState || moved == null)) {
            // Detach the inventory without the comparator notification from Level.removeBlockEntity.
            level.getChunkAt(pos).removeBlockEntity(pos);
        }
        if (oldState != newState && !level.setBlock(pos, newState, MOVE_FLAGS)) {
            if (previous != null) {
                level.setBlockEntity(previous);
            }
            return false;
        }
        if (moved != null) {
            level.setBlockEntity(moved);
        }
        return true;
    }

    private static void finishPlacement(ServerLevel level, BlockPos pos, BlockState oldState) {
        BlockState current = level.getBlockState(pos);
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity != null) {
            entity.setChanged();
        }
        // A block entity can change even when the block state is identical.
        level.sendBlockUpdated(pos, oldState, current, Block.UPDATE_CLIENTS);
        if (oldState != current) {
            level.updateNeighborsAt(pos, oldState.getBlock(), null);
            if (current.hasAnalogOutputSignal()) {
                level.updateNeighbourForOutputSignal(pos, current.getBlock());
            }
            int flags = Block.UPDATE_CLIENTS | Block.UPDATE_MOVE_BY_PISTON;
            oldState.updateIndirectNeighbourShapes(level, pos, flags);
            current.updateNeighbourShapes(level, pos, flags);
            current.updateIndirectNeighbourShapes(level, pos, flags);
        }
    }

    /** Takes the block away without drops. */
    public static boolean clear(ServerLevel level, BlockPos pos) {
        return new BlockMover(Blocks.AIR.defaultBlockState(), null).placeAt(level, pos);
    }
}
