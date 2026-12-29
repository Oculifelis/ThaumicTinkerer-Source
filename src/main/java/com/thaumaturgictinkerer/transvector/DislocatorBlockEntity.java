package com.thaumaturgictinkerer.transvector;

import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.device.BlockMover;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Transvector Dislocator (TT DISLOCATOR): on a redstone pulse, swaps the block in front of it with the block it is
 * bound to (up to 16 blocks away), block entity and all, and moves whatever stands on either spot along with it.
 * Unbreakable blocks and those tagged {@code thaumaturgictinkerer:dislocator_immovable} stay put.
 */
public class DislocatorBlockEntity extends TransvectorBlockEntity {
    private int cooldown;
    private boolean pulseStored;

    public DislocatorBlockEntity(BlockPos pos, BlockState state) {
        super(TTKRegistry.DISLOCATOR_BE.get(), pos, state);
    }

    @Override
    public int maxDistance() {
        return 16;
    }

    public static void serverTick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, DislocatorBlockEntity be) {
        if (be.cooldown > 0) {
            be.cooldown--;
            level.blockEntityChanged(pos);
        }
        BlockPos target = be.target();
        if (be.cooldown == 0 && be.pulseStored && (target == null || level.isLoaded(target))) {
            be.pulseStored = false;
            level.blockEntityChanged(pos);
            be.pulse();
        }
    }

    public void pulse() {
        BlockPos end = target();
        if (!(level instanceof ServerLevel server) || end == null || !server.isLoaded(end)) {
            return;
        }
        if (cooldown > 0 || BlockMover.swapping()) {
            pulseStored = true;
            server.blockEntityChanged(worldPosition);
            return;
        }
        BlockPos front = worldPosition.relative(getBlockState().getValue(BlockStateProperties.FACING));
        if (front.equals(end)) {
            return;
        }
        List<Entity> atEnd = server.getEntitiesOfClass(Entity.class, new AABB(end));
        List<Entity> atFront = server.getEntitiesOfClass(Entity.class, new AABB(front));
        cooldown = 10;
        if (movable(server, front) && movable(server, end) && !BlockMover.swap(server, front, end)) {
            cooldown = 0;
            return;
        }
        server.blockEntityChanged(worldPosition);
        Vec3 shift = Vec3.atLowerCornerOf(front.subtract(end));
        atEnd.forEach(e -> e.teleportTo(e.getX() + shift.x, e.getY() + shift.y, e.getZ() + shift.z));
        atFront.forEach(e -> e.teleportTo(e.getX() - shift.x, e.getY() - shift.y, e.getZ() - shift.z));
        server.playSound(null, worldPosition, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.6f, 1.4f);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        cooldown = tag.getInt("cooldown");
        pulseStored = tag.getBoolean("pulse_stored");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("cooldown", cooldown);
        tag.putBoolean("pulse_stored", pulseStored);
    }

    public static boolean isImmovable(ServerLevel level, BlockPos pos, BlockState state) {
        return state.getDestroySpeed(level, pos) < 0 || state.is(IMMOVABLE)
                || state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                || state.hasProperty(BlockStateProperties.BED_PART);
    }

    private static boolean movable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !isImmovable(level, pos, state) && !(state.getBlock() instanceof DislocatorBlock);
    }

    public static final net.minecraft.tags.TagKey<Block> IMMOVABLE =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, com.thaumaturgictinkerer.ThaumaturgicTinkerer.id("dislocator_immovable"));
}
