package com.thaumaturgictinkerer.device;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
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

    /** Removing the old block entity first keeps its contents from dropping when the block is replaced. */
    public void placeAt(ServerLevel level, BlockPos pos) {
        level.removeBlockEntity(pos);
        level.setBlock(pos, state, Block.UPDATE_ALL | Block.UPDATE_MOVE_BY_PISTON);
        if (data != null) {
            BlockEntity be = BlockEntity.loadStatic(pos, state, data, level.registryAccess());
            if (be != null) {
                level.setBlockEntity(be);
            }
        }
    }

    /** Takes the block away without drops. */
    public static void clear(ServerLevel level, BlockPos pos) {
        level.removeBlockEntity(pos);
        level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_MOVE_BY_PISTON);
    }
}
