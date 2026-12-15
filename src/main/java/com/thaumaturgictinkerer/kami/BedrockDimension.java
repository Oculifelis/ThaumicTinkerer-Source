package com.thaumaturgictinkerer.kami;

import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.portal.DimensionTransition;

/**
 * The Bedrock Dimension (TT WorldProviderBedrock): solid bedrock 256 high, threaded with ores (the dimension and its
 * ore features are datapack JSON). The portal at the overworld's floor drops you near the top, in a small pocket with a
 * way back above your head; the way back puts you within fifty blocks of where you are, on the surface.
 */
public final class BedrockDimension {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, ThaumaturgicTinkerer.legacyId("bedrock"));
    /** The highest bedrock layer. */
    public static final int TOP = 255;
    public static final int ARRIVAL = 251;

    private BedrockDimension() {
    }

    public static void travel(ServerPlayer player) {
        ServerLevel from = player.serverLevel();
        if (from.dimension().equals(LEVEL)) {
            ServerLevel home = from.getServer().getLevel(Level.OVERWORLD);
            if (home == null) {
                return;
            }
            RandomSource random = player.getRandom();
            for (int attempt = 0; attempt < 32; attempt++) {
                int x = player.getBlockX() + random.nextInt(101) - 50;
                int z = player.getBlockZ() + random.nextInt(101) - 50;
                BlockPos at = surfaceLanding(home, x, z);
                if (at != null) {
                    go(player, home, Vec3.atBottomCenterOf(at));
                    return;
                }
            }
            return;
        }
        ServerLevel bedrock = from.getServer().getLevel(LEVEL);
        if (bedrock == null) {
            return;
        }
        BlockPos origin = new BlockPos(player.getBlockX(), ARRIVAL, player.getBlockZ());
        BlockPos entry = entryLanding(bedrock, origin);
        if (entry != null) {
            go(player, bedrock, Vec3.atBottomCenterOf(entry));
        }
    }

    private static @Nullable BlockPos surfaceLanding(ServerLevel home, int x, int z) {
        BlockPos at = home.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z));
        BlockPos floor = at.below();
        var state = home.getBlockState(floor);
        if (!home.getWorldBorder().isWithinBounds(at) || home.isOutsideBuildHeight(at.above())
                || !home.isEmptyBlock(at) || !home.isEmptyBlock(at.above())
                || net.minecraft.world.entity.EntityType.PLAYER.isBlockDangerous(state)) {
            return null;
        }
        return state.isFaceSturdy(home, floor, Direction.UP) || home.getFluidState(floor).is(FluidTags.WATER) ? at : null;
    }

    private static @Nullable BlockPos entryLanding(ServerLevel bedrock, BlockPos origin) {
        // Reuse an existing chamber before excavating another column of native bedrock.
        for (boolean existing : new boolean[] {true, false}) {
            for (BlockPos cursor : BlockPos.withinManhattan(origin, 8, 0, 8)) {
                BlockPos at = cursor.immutable();
                BlockPos roof = at.above(2);
                if (!bedrock.getWorldBorder().isWithinBounds(at) || !bedrock.getBlockState(at.below()).isFaceSturdy(bedrock, at.below(), Direction.UP)) {
                    continue;
                }
                if (existing) {
                    if (!bedrock.getBlockState(roof).is(TTKRegistry.BEDROCK_PORTAL.get())
                            || !bedrock.isEmptyBlock(at) || !bedrock.isEmptyBlock(at.above())) {
                        continue;
                    }
                } else {
                    if (!bedrock.getBlockState(roof).is(Blocks.BEDROCK)
                            || !excavatable(bedrock, at) || !excavatable(bedrock, at.above())) {
                        continue;
                    }
                    bedrock.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
                    bedrock.setBlockAndUpdate(at.above(), Blocks.AIR.defaultBlockState());
                    bedrock.setBlockAndUpdate(roof, TTKRegistry.BEDROCK_PORTAL.get().defaultBlockState());
                }
                return at;
            }
        }
        return null;
    }

    private static boolean excavatable(ServerLevel level, BlockPos at) {
        return level.isEmptyBlock(at) || level.getBlockState(at).is(Blocks.BEDROCK);
    }

    private static void go(ServerPlayer player, ServerLevel to, Vec3 pos) {
        player.changeDimension(new DimensionTransition(to, pos, Vec3.ZERO, player.getYRot(), player.getXRot(), DimensionTransition.PLACE_PORTAL_TICKET));
        to.playSound(null, pos.x, pos.y, pos.z, SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.3f, 1.2f);
    }
}
