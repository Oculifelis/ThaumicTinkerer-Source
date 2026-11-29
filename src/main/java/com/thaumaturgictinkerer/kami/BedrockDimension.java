package com.thaumaturgictinkerer.kami;

import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
            int x = player.getBlockX() + random.nextInt(101) - 50;
            int z = player.getBlockZ() + random.nextInt(101) - 50;
            int y = Math.min(home.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), 120) + 3;
            go(player, home, new Vec3(x + 0.5, y, z + 0.5));
            return;
        }
        ServerLevel bedrock = from.getServer().getLevel(LEVEL);
        if (bedrock == null) {
            return;
        }
        BlockPos at = new BlockPos(player.getBlockX(), ARRIVAL, player.getBlockZ());
        // A pocket two wide, stone underfoot, the portal home overhead, in reach of a jump.
        for (int dx = 0; dx <= 1; dx++) {
            for (int dz = 0; dz <= 1; dz++) {
                for (int dy = -1; dy <= 2; dy++) {
                    BlockPos p = at.offset(dx, dy, dz);
                    bedrock.setBlockAndUpdate(p, dy == -1 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
            }
        }
        bedrock.setBlockAndUpdate(at.above(2), TTKRegistry.BEDROCK_PORTAL.get().defaultBlockState());
        go(player, bedrock, Vec3.atBottomCenterOf(at));
    }

    private static void go(ServerPlayer player, ServerLevel to, Vec3 pos) {
        player.changeDimension(new DimensionTransition(to, pos, Vec3.ZERO, player.getYRot(), player.getXRot(), DimensionTransition.PLACE_PORTAL_TICKET));
        to.playSound(null, pos.x, pos.y, pos.z, SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.3f, 1.2f);
    }
}
